package dev.fzconnect;
/** Experimental 0x56 fuel-rate decoder. All outputs are estimates, not tank readings. */
public final class FuelMeter {
 public static final long MAX_GAP_MS=1000;
 public static int raw(byte[] b){
  if(b==null||b.length!=30||!Protocol.valid(b)||Protocol.u(b,0)!=0x56||Protocol.u(b,1)!=5)return -1;
  int[] positions={2,7,14,19,24},ids={0x0A,0x16,0x3A,0x3E,0x45},lengths={2,4,2,2,1};
  for(int i=0;i<positions.length;i++){int p=positions[i];if(Protocol.u(b,p)!=2||Protocol.u(b,p+1)!=ids[i]||Protocol.u(b,p+2)!=lengths[i])return -1;}
  if(Protocol.u(b,22)!=0)return -1;
  return Protocol.u(b,23);
 }
 public static byte[] unhex(String hex){if(hex==null||hex.length()!=60)return null;byte[] b=new byte[30];for(int i=0;i<b.length;i++){int hi=Character.digit(hex.charAt(i*2),16),lo=Character.digit(hex.charAt(i*2+1),16);if(hi<0||lo<0)return null;b[i]=(byte)((hi<<4)|lo);}return b;}
 public static double flow(int raw){return raw<0||raw>255?Double.NaN:raw*.01;}
 public static double mileage(double speed,int raw){return Double.isFinite(speed)&&speed>=0&&raw>0&&raw<=255?speed/(raw*.036):Double.NaN;}
 public static double consumption(double kmL){return Double.isFinite(kmL)&&kmL>0?100/kmL:Double.NaN;}
 public static final class Total {
  private long last=-1;private int lastRaw=-1;
  public long coveredMs;public double litres;public int samples,gaps;
  public void reset(){last=-1;lastRaw=-1;coveredMs=0;litres=0;samples=0;gaps=0;}
  public void interrupt(){if(last>=0)gaps++;last=-1;lastRaw=-1;}
  public void add(long time,int raw){if(raw<0||raw>255||time<0){interrupt();return;}if(last>=0){long dt=time-last;if(dt>0&&dt<=MAX_GAP_MS){litres+=flow(lastRaw)*dt/1000000.0;coveredMs+=dt;}else if(dt<0||dt>MAX_GAP_MS)gaps++;}last=time;lastRaw=raw;samples++;}
  public double coverage(long durationMs){return durationMs>0?Math.min(1,coveredMs/(double)durationMs):0;}
  public double average(double km,long durationMs){return coverage(durationMs)>=.90&&km>0&&litres>0?km/litres:Double.NaN;}
 }
}
