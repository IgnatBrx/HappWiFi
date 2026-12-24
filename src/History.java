package local.home.happwifi;
final class History {
    static final int LIMIT=200;
    static String add(String old,String time,String screen,String lock,String msg){
        String line=time+"   "+screen+" · "+lock+"   |   "+msg.replace('\n',' ').replace('\r',' ');
        String value=old.isEmpty()?line:line+"\n"+old;
        int n=0;
        for(int i=0;i<value.length();i++)if(value.charAt(i)=='\n'&&++n==LIMIT)return value.substring(0,i);
        return value;
    }
}
