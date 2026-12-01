package dev.reflash.client;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.*;

final class MicComparison {
    volatile String message="";
    private volatile Thread task;
    private volatile byte[] sample;
    private volatile Clip playback;
    boolean ready(){return sample!=null;}
    synchronized void stop() {
        if(task!=null)task.interrupt();
        task=null;
        if(playback!=null){playback.close();playback=null;}
    }
    private synchronized void start(String status, Job job) {
        stop();
        message=status;
        task=Thread.ofPlatform().daemon().unstarted(()->{
            try {job.run();}
            catch(Exception e){synchronized(this){if(task==Thread.currentThread()) message=e instanceof LineUnavailableException ? "Audio device unavailable." : "Audio test failed. Check mic, output and FFmpeg.";}}
        });
        task.start();
    }
    private interface Job {void run() throws Exception;}
    synchronized void record(String device){
        sample=null;
        start("Recording 5 seconds. Speak normally.",()->{
            try(var line=ReFlashSafeSound.open(device,false)){
                line.start();
                var f=line.getFormat();
                byte[] data=new byte[(int)f.getFrameRate()*5*f.getFrameSize()];
                int n=0;
                long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(9);
                while(n<data.length && System.nanoTime()<until) {
                    if(Thread.interrupted()) return;
                    int available = Math.min(data.length - n, line.available());
                    int length = available - available % f.getFrameSize();
                    if (length > 0) n += line.read(data, n, length);
                    else Thread.sleep(8);
                }
                if(n!=data.length)throw new IOException("Input timed out");
                var wav=new ByteArrayOutputStream();
                AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(data),f,n/f.getFrameSize()),AudioFileFormat.Type.WAVE,wav);
                synchronized(this){if(task==Thread.currentThread()){sample=wav.toByteArray();message="Sample ready. Compare Before and After.";}}
            }
        });
    }
    synchronized void play(boolean after,boolean direct,double micLevel){
        byte[] input=sample;
        if(input==null){message="Record a sample first.";return;}
        if(after&&!BetaSetting.enabled()){message="Enable the beta to hear After.";return;}
        start("Preparing "+(after?"After":"Before")+"...",()->{
            Path dir=Files.createTempDirectory("reflash-mic-test-");
            Path src=dir.resolve("sample.wav"),out=dir.resolve("preview.wav");
            try{
                Files.write(src,input);
                String ff=VoiceIsolation.binary();
                render(ff,src,out,after,direct,micLevel);
                try(var stream=AudioSystem.getAudioInputStream(out.toFile())){
                    var clip=AudioSystem.getClip();
                    try{
                        var finished = new CountDownLatch(1);
                        clip.addLineListener(event -> {
                            if (event.getType() == LineEvent.Type.STOP) finished.countDown();
                        });
                        clip.open(stream);
                        synchronized(this){
                            if(task!=Thread.currentThread()){clip.close();return;}
                            playback=clip;message=after?"Playing After":"Playing Before";clip.start();
                        }
                        if (!finished.await(8, TimeUnit.SECONDS)) throw new IOException("Playback timed out");
                        synchronized(this){if(task==Thread.currentThread())message="Sample ready. Compare Before and After.";}
                    }finally{clip.close();}
                }
            }finally{Files.deleteIfExists(out);Files.deleteIfExists(src);Files.deleteIfExists(dir);}
        });
    }
    static void render(String ff,Path src,Path out,boolean after,boolean direct,double micLevel) throws Exception {
        var args=new ArrayList<>(List.of(ff,"-v","error","-nostdin","-y"));
        VoiceIsolation.audition.set(after);
        try {
            List<String> cmd;
            if(direct){
                cmd=ReFlashAudioMuxer.command(ff,out,src,null,true,false,micLevel,1,out);
                args.addAll(List.of("-i",src.toString(),"-af",cmd.get(cmd.indexOf("-af")+1)));
            } else {
                cmd=ReFlashAudioEngine63.command(ff,out,out,src,out,ReFlashMicQuality.get(),0L);
                // Supply the export graph with a silent desktop and the recorded mic in slot 2.
                args.addAll(List.of("-f","lavfi","-i","anullsrc=r=48000:cl=mono","-f","lavfi","-i","anullsrc=r=48000:cl=stereo",
                    "-i",src.toString(),"-filter_complex",cmd.get(cmd.indexOf("-filter_complex")+1),"-map","[out]"));
            }
            if(after && cmd.stream().anyMatch(s->s.contains("Unavailable - original settings used")))throw new IOException("FFmpeg unavailable");
        }finally{VoiceIsolation.audition.remove();}
        args.addAll(List.of("-t","5","-ar","48000","-ac","1","-c:a","pcm_s16le",out.toString()));
        var process=new ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try{if(!process.waitFor(12,TimeUnit.SECONDS)||process.exitValue()!=0)throw new IOException("Preview render failed");}
        finally{if(process.isAlive())process.destroyForcibly();}
    }
}
