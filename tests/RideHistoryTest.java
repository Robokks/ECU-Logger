import dev.fzconnect.RideHistory;
import java.io.*;
import java.nio.file.*;
public class RideHistoryTest {
 static String row(String time,String src,String valid,String rpm,String speed,String odo,String voltage,String lat,String lon){String[] c=new String[19];java.util.Arrays.fill(c,"");c[0]=time;c[1]=src;c[3]=valid;c[5]=rpm;c[6]=speed;c[7]=odo;c[8]=voltage;c[14]=lat;c[15]=lon;return String.join(",",c);}
 public static void main(String[] args)throws Exception{File f=File.createTempFile("ride", ".csv");try{Files.writeString(f.toPath(),"header\n"+row("1000","BLE","true","1000","10","23332.6","12.3","","")+"\n"+row("2000","BLE","true","2000","50","23333.6","","","")+"\n"+row("3000","BLE","true","0","0","0","","","")+"\n"+row("4000","BLE","false","9000","200","99999","15","","")+"\n"+row("2000","GPS","","","","","","12.7","77.8")+"\n");RideHistory h=RideHistory.load(f);if(h.rows.size()!=3||h.maxSpeed!=50||h.maxRpm!=2000||Math.abs(h.distance()-1)>1e-8||h.gps.size()!=1||!Double.isNaN(h.rows.get(1).voltage))throw new AssertionError();System.out.println("Ride history tests passed");}finally{f.delete();}}
}
