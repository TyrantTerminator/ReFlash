package dev.reflash.client;
import java.nio.file.*;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import net.minecraft.class_310;

public final class ExportVoiceResult {
    static volatile String last="";
    public static void saved(Path file) {
        try (var in=new RandomAccessFile(file.toFile(),"r")) {
            String value=read(in,in.length(),0);
            String summary="Voice Enhancement: "+(value==null?"Unreported":value);
            last=summary;
            System.out.println("[ReFlash] "+file.getFileName()+" - "+summary);
            class_310.method_1551().execute(()->ReFlashClient.notifyPlayer(summary));
        } catch(Exception | LinkageError ignored) {}
    }
    private static String read(RandomAccessFile in,long end,int depth) throws java.io.IOException {
        while(in.getFilePointer()+8<=end){
            long start=in.getFilePointer(),size=Integer.toUnsignedLong(in.readInt());
            int type=in.readInt();
            if(size==1) size=in.readLong();
            if(size==0) size=end-start;
            if(size<in.getFilePointer()-start || size>end-start) return null;
            long next=start+size;
            int[] parents={0x6d6f6f76,0x75647461,0x6d657461,0x696c7374,0xa9636d74};
            if(depth<parents.length && type==parents[depth]){
                if(depth==2) in.skipBytes(4);
                String result=read(in,next,depth+1);
                if(result!=null)return result;
            } else if(depth==parents.length && type==0x64617461 && size>=16 && size<=512){
                in.skipBytes(8);
                byte[] bytes=new byte[(int)(next-in.getFilePointer())];
                in.readFully(bytes);
                String text=new String(bytes,StandardCharsets.UTF_8);
                if(text.startsWith("ReFlash Voice Enhancement: ")) return text.substring("ReFlash Voice Enhancement: ".length());
            }
            in.seek(next);
        }
        return null;
    }
}
