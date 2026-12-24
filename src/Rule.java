package local.home.happwifi;
final class Rule {
    static final int UNKNOWN=0, HOME=1, AWAY=2;
    private int enter=2500, leave=5000;
    void delays(int homeMs,int awayMs){
        enter=Math.min(30000,Math.max(1000,homeMs));
        leave=Math.min(30000,Math.max(1000,awayMs));
    }
    boolean settling(){return candidate!=UNKNOWN && candidate!=handled;}
    private int candidate, handled;
    private long since;
    static int network(boolean wifi,boolean mobile,String ssid,String home){
        if(!wifi) return mobile ? AWAY : UNKNOWN;
        if(ssid==null||ssid.isEmpty()||"<unknown ssid>".equalsIgnoreCase(ssid))return UNKNOWN;
        for(String known:home.split("\n")) if(ssid.equals(known)) return HOME;
        return AWAY;
    }
    boolean command(int zone,boolean vpn,long now){
        if(zone!=candidate){candidate=zone;since=now;}
        if(zone==UNKNOWN||zone==handled||now-since<(zone==HOME?enter:leave))return false;
        handled=zone;
        return (zone==HOME)==vpn;
    }
}
