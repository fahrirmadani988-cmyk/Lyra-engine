package id.jabar.asisten;
public final class PreferencesTest {
    private static void expect(String a,String b){if(!a.equals(b))throw new AssertionError(a+" vs "+b);}
    public static void main(String[] args){
        expect(Preferences.voice(29,false,true),"none");
        expect(Preferences.voice(30,false,false),"none");
        expect(Preferences.voice(30,false,true),"system");
        expect(Preferences.voice(31,true,true),"local");
        expect(Preferences.voice(35,true,false),"local");
        expect(Preferences.voice(35,false,true),"system");
        if(Preferences.canListen("system","local")||Preferences.canListen("none","system")||
           !Preferences.canListen("system","system")||!Preferences.canListen("local","local"))throw new AssertionError();
        expect(Preferences.resolve("system",false),"dawn");
        expect(Preferences.resolve("system",true),"glass");
        expect(Preferences.resolve("untrusted",false),"glass");
        for(String t:new String[]{"forest","glass","dawn","oled"})expect(Preferences.resolve(t,true),t);
        System.out.println("Android 11 voice choice, consent and theme resolution passed");
    }
}
