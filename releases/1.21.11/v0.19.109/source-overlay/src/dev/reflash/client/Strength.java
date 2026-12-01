package dev.reflash.client;
import java.nio.file.*;
import java.io.IOException;
import java.util.Locale;

enum Strength {
    Light(0.8, -0.8, 0.9, 0.46, "-75/-75|-53/-53|-38/-36|-29/-27|-20/-19|-13/-14|-5/-8|0/-6"),
    Balanced(1.2, -1.7, 1.8, 0.50, "-75/-75|-53/-53|-38/-34|-29/-25|-20/-19|-13/-16|-5/-11|0/-9"),
    Strong(1.7, -2.3, 2.4, 0.53, "-75/-75|-53/-53|-38/-32|-29/-23|-20/-18|-13/-17|-5/-13|0/-10");

    final String filter;

    Strength(double body, double boxiness, double presence, double deEss, String levelCurve) {
        // Bounded gain around quiet words, unity gain below -53 dBFS, and a soft knee near speech peaks.
        filter = String.format(Locale.ROOT,
            "aformat=sample_fmts=fltp,highpass=f=62,equalizer=f=170:t=q:w=0.85:g=%s,equalizer=f=380:t=q:w=1:g=%s,"
            + "equalizer=f=2550:t=q:w=0.95:g=%s,"
            + "compand=attacks=0.018:decays=0.16:soft-knee=3:volume=-65:points=%s,"
            + "deesser=i=%s:m=0.65:f=0.45",
            body, boxiness, presence, levelCurve, deEss);
    }

    private static volatile Strength current;
    private static Path path(){return BetaSetting.file().resolveSibling("reflash-voice-strength.txt");}
    static synchronized Strength get(){
        if(current==null) try {current=valueOf(Files.readString(path()).trim());}
        catch(IOException|IllegalArgumentException e){current=Balanced;}
        return current;
    }
    static synchronized void next() throws IOException {
        Strength value=values()[(get().ordinal()+1)%values().length];
        Path config=path();
        Files.createDirectories(config.getParent());
        Path temp=Files.createTempFile(config.getParent(),"voice-strength",".tmp");
        try {
            Files.writeString(temp,value.name());
            try { Files.move(temp,config,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException e){Files.move(temp,config,StandardCopyOption.REPLACE_EXISTING);}
            current=value;
        } finally {Files.deleteIfExists(temp);}
    }
}
