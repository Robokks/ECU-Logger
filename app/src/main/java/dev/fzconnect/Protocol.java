package dev.fzconnect;
public final class Protocol {
 public static int u(byte[] b,int i){return b[i]&255;}
 public static int be(byte[] b,int i,int n){int v=0;while(n-->0)v=(v<<8)|u(b,i++);return v;}
 public static boolean valid(byte[] b){if(b==null||b.length<2)return false;int sum=0;for(byte x:b)sum+=x&255;return (sum&255)==0;}
 public static boolean primary(byte[] b){return valid(b)&&b.length==47&&u(b,0)==85&&u(b,1)==2&&u(b,2)==0&&u(b,3)==1&&u(b,4)==33;}
 public static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b){int v=x&255;s.append("0123456789ABCDEF".charAt(v>>4)).append("0123456789ABCDEF".charAt(v&15));}return s.toString();}
 public static final class Sample {
  public final int rpm,speed,gear,switches,dtcCount,dtc,voltageRaw;public final double odo,voltage,throttle,pressure;public final int engineTemp,airTemp;
  public Sample(byte[] b){if(!primary(b))throw new IllegalArgumentException("Invalid primary frame");rpm=be(b,5,2);speed=u(b,7);voltageRaw=u(b,11);voltage=voltageRaw*18.75/256;throttle=u(b,13)*125.0/256;engineTemp=u(b,19)-30;airTemp=u(b,20)-30;pressure=u(b,23)*1270.0/256;gear=u(b,24);switches=u(b,26);dtcCount=u(b,28);dtc=be(b,29,2);odo=be(b,42,3)/10.0;}
 }
}
