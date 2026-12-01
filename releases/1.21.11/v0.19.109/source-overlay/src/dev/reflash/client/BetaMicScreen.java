package dev.reflash.client;
import net.minecraft.*;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import dev.reflash.core.Preferences;

public final class BetaMicScreen extends class_437 {
    private final class_437 parent;
    private final MicComparison test=new MicComparison();
    private class_4185 preset,toggle,strength,after,before;
    private static class_2561 text(String s){return class_2561.method_43470(s);}
    private BetaMicScreen(class_437 parent){super(text("Microphone settings"));this.parent=parent;}
    public static void open(Object parent){class_310.method_1551().method_1507(new BetaMicScreen((class_437)parent));}
    private int top(){return field_22790/2-79;}
    @Override protected void method_25426(){
        int x=field_22789/2-116,y=top();
        preset=button(x,y,232,"",()->{test.stop();ReFlashMicQuality.next();test.message="";});
        toggle=button(x,y+23,232,"",this::toggle);
        strength=button(x,y+46,232,"",()->{try{test.stop();Strength.next();test.message="";}catch(IOException e){test.message="Could not save strength."; }});
        button(x,y+72,232,"Record 5-second sample",()->test.record(ReFlashClient.preferences().screenMicDevice()));
        before=button(x,y+95,114,"Play Before",()->play(false));
        after=button(x+118,y+95,114,"Play After",()->play(true));
        button(x,y+153,232,"Done",this::method_25419);
        refresh();
    }
    private void play(boolean enhanced){
        boolean direct=ReFlashClient.preferences().recordingMode()==Preferences.RecordingMode.SCREEN_VIDEO;
        var cfg=ReFlash112AudioOptions.read(FabricLoader.getInstance().getGameDir());
        test.play(enhanced,direct,cfg.mic()/100.0);
    }
    private class_4185 button(int x,int y,int w,String label,Runnable action){
        return method_37063(class_4185.method_46430(text(label),b->action.run()).method_46434(x,y,w,20).method_46431());
    }
    private void refresh(){
        preset.method_25355(text(ReFlashMicQuality.label()));
        toggle.method_25355(text("Voice Enhancement (Beta): "+(BetaSetting.enabled()?"On":"Off")));
        strength.method_25355(text("Strength: "+Strength.get()));
        before.field_22763=test.ready();
        after.field_22763=test.ready()&&BetaSetting.enabled();
    }
    @Override public void method_25393(){refresh();}
    private void toggle(){
        if(BetaSetting.enabled()){save(false);return;}
        class_310.method_1551().method_1507(new class_410(yes->{
            if(yes)save(true);
            class_310.method_1551().method_1507(this);
        },text("Enable Voice Enhancement (Beta)?"),text("Lifts quiet words and softens sharp S sounds during export. The result depends on your mic and room. Try Before and After to hear it on your mic."),text("Enable beta"),text("Keep off")));
    }
    private void save(boolean value){try{test.stop();BetaSetting.save(value);test.message="";}catch(IOException|SecurityException e){test.message="Could not save settings.";}}
    @Override public void method_25432(){test.stop();super.method_25432();}
    @Override public void method_25419(){class_310.method_1551().method_1507(parent);}
    @Override public void method_25394(class_332 d,int x,int y,float t){
        super.method_25394(d,x,y,t);
        d.method_27534(field_22793,text("Microphone settings"),field_22789/2,top()-17,-1);
        d.method_27534(field_22793,text(test.message),field_22789/2,top()+120,-1);
        if(!ExportVoiceResult.last.isEmpty())d.method_27534(field_22793,text("Last export • "+ExportVoiceResult.last),field_22789/2,top()+136,-1);
    }
}
