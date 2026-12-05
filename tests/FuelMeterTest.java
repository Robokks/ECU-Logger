import dev.fzconnect.*;
import java.io.*;
import java.nio.file.*;
public class FuelMeterTest {
 static void eq(double a,double b){if(!Double.isFinite(a)||Math.abs(a-b)>1e-8)throw new AssertionError(a+" != "+b);}
 static byte[] frame(int raw){byte[] b={0x56,5,2,10,2,0,0,2,22,4,0,0,0,0,2,58,2,0,0,2,62,2,0,(byte)raw,2,69,1,0,0,0};int sum=0;for(byte x:b)sum+=x&255;b[29]=(byte)-sum;return b;}
 static String line(long time,String type,String hex){String[] c=new String[19];java.util.Arrays.fill(c,"");c[0]=""+time;c[1]="BLE";c[2]=type;c[3]="true";c[4]=hex;return String.join(",",c);}
 public static void main(String[] args)throws Exception{
  byte[] b=frame(50);if(FuelMeter.raw(b)!=50||FuelMeter.raw(FuelMeter.unhex(Protocol.hex(b)))!=50)throw new AssertionError();b[23]++;if(FuelMeter.raw(b)!=-1)throw new AssertionError("checksum");eq(FuelMeter.flow(50),.5);eq(FuelMeter.mileage(72,50),40);eq(FuelMeter.consumption(40),2.5);if(!Double.isNaN(FuelMeter.mileage(0,0))||!Double.isNaN(FuelMeter.consumption(0)))throw new AssertionError("zero division");
  FuelMeter.Total t=new FuelMeter.Total();t.add(1000,50);t.add(2000,50);eq(t.litres,.0005);t.add(5000,50);eq(t.litres,.0005);t.interrupt();t.add(5100,0);t.add(5200,50);eq(t.litres,.0005);if(!Double.isNaN(t.average(1,4200)))throw new AssertionError("coverage");t.reset();t.add(0,100);t.add(1000,100);eq(t.average(.04,1000),40);eq(t.coverage(1000),1);
  File f=File.createTempFile("fuel-test",".csv");try{String hex=Protocol.hex(frame(50));Files.writeString(f.toPath(),"header\n"+line(1000,"86",hex)+"\n"+line(2000,"86",hex)+"\n");RideHistory h=RideHistory.load(f);eq(h.fuel.litres,.0005);eq(h.fuel.coverage(h.durationMs()),1);}finally{f.delete();}
  System.out.println("Fuel decoder, units, gaps and historical CSV tests passed");
 }
}
