package local.home.happwifi;
final class History {
    static final int LIMIT=200;
    static String network(int zone,boolean wifi,String ssid){
        if(zone==Rule.HOME)return "Домашний Wi-Fi · "+ssid;
        if(zone==Rule.AWAY)return wifi?"Другой Wi-Fi":"Мобильная сеть";
        return wifi?"Wi-Fi · имя сети недоступно":"Нет доступной сети";
    }
    static String add(String old,String time,boolean awake,boolean locked,String msg){
        String line=time+(awake?"   экран активен":"   экран погашен")
          +(locked?" · заблокирован":" · разблокирован")+"   |   "+msg.replace('\n',' ').replace('\r',' ');
        String value=old.isEmpty()?line:line+"\n"+old;
        int n=0;
        for(int i=0;i<value.length();i++)if(value.charAt(i)=='\n'&&++n==LIMIT)return value.substring(0,i);
        return value;
    }
}
