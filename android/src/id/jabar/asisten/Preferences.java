package id.jabar.asisten;

/** Pure decisions shared by the Android service and settings UI. */
final class Preferences {
    static String theme(String input) {
        return input!=null && input.matches("glass|dawn|forest|oled|system")?input:"glass";
    }
    static String resolve(String input,boolean night) {
        String name=theme(input);
        return "system".equals(name)?(night?"glass":"dawn"):name;
    }
    static String voice(int sdk,boolean local,boolean system){
        if(sdk>=31 && local)return "local";
        if(sdk>=30 && system)return "system";
        return "none";
    }
    static boolean canListen(String available,String accepted){
        return "local".equals(available)||("system".equals(available)&&"system".equals(accepted));
    }
}
