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
    static final int WIFI=1, CELL=2;
    // A connected Wi-Fi radio may be idle while Android routes traffic over cellular.
    static int route(boolean defaultWifi, boolean defaultCell, boolean vpn,
                     boolean validWifi, boolean validCell) {
        if(defaultCell && !defaultWifi) return CELL;
        if(defaultWifi && !defaultCell && validWifi) return WIFI;
        if(vpn && !defaultCell && !defaultWifi && validWifi && !validCell) return WIFI;
        if(vpn && !validWifi && validCell) return CELL;
        return UNKNOWN;
    }
    boolean command(int zone,boolean vpn,long now){
        if(zone!=candidate){candidate=zone;since=now;}
        if(zone==UNKNOWN||zone==handled||now-since<(zone==HOME?enter:leave))return false;
        handled=zone;
        return (zone==HOME)==vpn;
    }
}
