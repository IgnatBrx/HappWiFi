package local.home.happwifi;
import android.app.*;
import android.content.*;
import android.net.*;
import android.net.wifi.*;
import android.location.LocationManager;
import android.os.*;
import static android.net.NetworkCapabilities.*;

public class Watch extends Service {
    static final String GH="su.happ.proxyutility", GP="com.happproxy";
    static boolean has(Context c,String pkg){
        try{return c.getPackageManager().getApplicationInfo(pkg,0).enabled;}
        catch(Exception ex){return false;}
    }
    static String pkg(Context c){return has(c,GH)?GH:GP;}
    static String action(String prefix){return prefix+".action.widget.click";}
    static int receivers(Context c,String prefix){
        int count=0;
        Intent i=new Intent(action(prefix)).setPackage(pkg(c));
        for(android.content.pm.ResolveInfo ri:c.getPackageManager().queryBroadcastReceivers(i,0)){
            if(ri.activityInfo!=null && ri.activityInfo.exported && ri.activityInfo.permission==null) count++;
        }
        return count;
    }
    static String preferred(Context c){
        if(!pkg(c).equals(GH))return GP;
        return receivers(c,GP)>0 && receivers(c,GH)==0 ? GP : GH;
    }
    static String saved(Context c){
        String p=c.getSharedPreferences("home",0).getString("verified-"+pkg(c),"");
        return p.equals(GP)||(p.equals(GH)&&pkg(c).equals(GH))?p:"";
    }
    static volatile boolean running,testing;
    static int failure;
    static int network;
    static String homeName;
    static String networkText(Context c){
        if(network==0)return c.getString(R.string.wait_network);
        return network==R.string.home_wifi?c.getString(network,homeName):c.getString(network);
    }
    final Handler handler=new Handler(Looper.getMainLooper());
    final Rule rule=new Rule();
    ConnectivityManager cm;
    ConnectivityManager.NetworkCallback callback, defaultCallback;
    long verifyAt;
    boolean expected;
    Boolean previousVpn;
    String previousNetwork;
    long sentAt;
    void record(String event){Journal.log(this,event);}
    static String homes(Context c){
        SharedPreferences p=c.getSharedPreferences("home",0);
        return p.getString("homes",p.getString("ssid",""));
    }
    static String current(Context ctx){
        if(!ctx.getSystemService(LocationManager.class).isLocationEnabled())return null;
        WifiInfo info=ctx.getApplicationContext().getSystemService(WifiManager.class).getConnectionInfo();
        String id=info==null?null:info.getSSID();
        if(id==null || id.length()<=2 || id.charAt(0)!=34 || id.charAt(id.length()-1)!=34)return null;
        return id.substring(1,id.length()-1);
    }
    static boolean installed(Context c){
        return has(c,GH)||has(c,GP);
    }
    static boolean active(Context c){
        ConnectivityManager manager=c.getSystemService(ConnectivityManager.class);
        for(Network n:manager.getAllNetworks()){
            NetworkCapabilities cap=manager.getNetworkCapabilities(n);
            if(cap!=null&&cap.hasTransport(TRANSPORT_VPN))return true;
        }
        return false;
    }
    static boolean send(Context c,boolean was){return send(c,was,saved(c));}
    static boolean send(Context c,boolean was,String prefix){
        if(!GP.equals(prefix)&&!GH.equals(prefix))return false;
        if(!installed(c)||active(c)!=was)return false;
        try{
            c.sendBroadcast(new Intent(action(prefix)).setPackage(pkg(c)).addFlags(Intent.FLAG_RECEIVER_FOREGROUND));
            return true;
        }catch(SecurityException ex){return false;}
    }
    public IBinder onBind(Intent intent){return null;}
    public void onCreate(){
        super.onCreate();
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("watch",getString(R.string.channel),NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,"watch").setSmallIcon(android.R.drawable.ic_menu_mylocation)
          .setContentTitle("HappWiFi").setContentText(getString(R.string.notification)).setOngoing(true).setContentIntent(open).build());
        SharedPreferences opts=getSharedPreferences("home",0);
        rule.delays(opts.getInt("enter",2500),opts.getInt("leave",5000));
        network=0;failure=0;running=true;record(getString(R.string.started));

        cm=getSystemService(ConnectivityManager.class);
        callback=new ConnectivityManager.NetworkCallback(){
            public void onAvailable(Network n){wake();}
            public void onLost(Network n){wake();}
            public void onCapabilitiesChanged(Network n, NetworkCapabilities c){wake();}
            void wake(){handler.removeCallbacks(tick);handler.post(tick);}
        };
        cm.registerNetworkCallback(new NetworkRequest.Builder().clearCapabilities().addCapability(NET_CAPABILITY_INTERNET).build(),callback,handler);
        defaultCallback=new ConnectivityManager.NetworkCallback(){
            public void onAvailable(Network n){wake();}
            public void onLost(Network n){wake();}
            public void onCapabilitiesChanged(Network n,NetworkCapabilities c){wake();}
            void wake(){handler.removeCallbacks(tick);handler.post(tick);}
        };
        cm.registerDefaultNetworkCallback(defaultCallback,handler);
        handler.post(tick);
    }
    public int onStartCommand(Intent i,int flags,int id){return START_NOT_STICKY;}
    int zone(){
        Network selected=cm.getActiveNetwork();
        NetworkCapabilities d=selected==null?null:cm.getNetworkCapabilities(selected);
        homeName=null;
        if(d==null || !d.hasCapability(NET_CAPABILITY_INTERNET)){
            network=R.string.offline;
            return Rule.UNKNOWN;
        }
        boolean vpn=d.hasTransport(TRANSPORT_VPN);
        boolean wifiPresent=false,validWifi=false,validCell=false;
        for(Network n:cm.getAllNetworks()){
            NetworkCapabilities c=cm.getNetworkCapabilities(n);
            if(c==null||c.hasTransport(TRANSPORT_VPN)||!c.hasCapability(NET_CAPABILITY_INTERNET))continue;
            wifiPresent|=c.hasTransport(TRANSPORT_WIFI);
            if(!c.hasCapability(NET_CAPABILITY_VALIDATED))continue;
            validWifi|=c.hasTransport(TRANSPORT_WIFI) && (vpn || n.equals(selected));
            validCell|=c.hasTransport(TRANSPORT_CELLULAR);
        }
        int route=Rule.route(d.hasTransport(TRANSPORT_WIFI),d.hasTransport(TRANSPORT_CELLULAR),
                             vpn,validWifi,validCell);
        if(route==Rule.CELL){
            network=wifiPresent?R.string.fallback_mobile:R.string.mobile;
            return Rule.AWAY;
        }
        if(route!=Rule.WIFI){
            network=R.string.route_pending;
            return Rule.UNKNOWN;
        }
        String ssid=current(this);
        int z=Rule.network(true,false,ssid,homes(this));
        network=z==Rule.HOME?R.string.home_wifi:z==Rule.AWAY?R.string.other_wifi:R.string.unknown_wifi;
        homeName=z==Rule.HOME?ssid:null;
        return z;
    }
    final Runnable tick=new Runnable(){
        public void run(){
            if(!running)return;
            try{
                long now=SystemClock.elapsedRealtime();
                int z=zone();
                boolean vpn=active(Watch.this);
                String networkName=networkText(Watch.this);
                if(!networkName.equals(previousNetwork)){
                    record(networkName);previousNetwork=networkName;
                }
                if(previousVpn==null)record(vpn?getString(R.string.initial_on):getString(R.string.initial_off));
                else if(previousVpn!=vpn && verifyAt==0) record(vpn?getString(R.string.external_on):getString(R.string.external_off));
                previousVpn=vpn;
                if(verifyAt>0){
                    if(vpn==expected){record(getString(vpn?R.string.confirm_on:R.string.confirm_off,(now-sentAt)/1000.0));verifyAt=0;}
                    else if(now>=verifyAt){failure=R.string.no_reply;record(getString(failure));stopSelf();return;}
                }
                if(verifyAt==0 && rule.command(z,vpn,now)){
                    if(z!=zone() || !send(Watch.this,vpn)){failure=R.string.changed;record(getString(failure));stopSelf();return;}
                    sentAt=now;expected=!vpn;verifyAt=now+12000;
                    record(expected?getString(R.string.command_on):getString(R.string.command_off));
                }
                handler.postDelayed(this,verifyAt>0?800:rule.settling()?500:15000);
            }catch(SecurityException e){failure=R.string.location_lost;record(getString(failure));stopSelf();}
        }
    };
    public void onDestroy(){
        record(getString(R.string.service_stopped));running=false;network=0;homeName=null;
        if(defaultCallback!=null)cm.unregisterNetworkCallback(defaultCallback);
        if(callback!=null)cm.unregisterNetworkCallback(callback);
        handler.removeCallbacksAndMessages(null);super.onDestroy();
    }
}
