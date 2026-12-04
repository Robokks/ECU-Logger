package dev.fzconnect;
import java.io.*;
import java.util.*;
public final class RideHistory {
 public static final class Row {public final long time;public final int rpm,speed;public final double odo,voltage;Row(long t,int r,int s,double o,double v){time=t;rpm=r;speed=s;odo=o;voltage=v;}}
 public final String name;public final ArrayList<Row> rows=new ArrayList<>();public final ArrayList<double[]> gps=new ArrayList<>();public int maxSpeed,maxRpm;double first=Double.NaN,last=Double.NaN;
 RideHistory(String name){this.name=name;}
 public double distance(){return Double.isFinite(first)&&Double.isFinite(last)&&last>=first?last-first:0;}
 public static RideHistory load(File file)throws IOException{RideHistory h=new RideHistory(file.getName());try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(file),java.nio.charset.StandardCharsets.UTF_8))){String line;r.readLine();while((line=r.readLine())!=null){String[] c=line.split(",",-1);try{if(c.length<2)continue;if(c[1].equals("BLE")&&c.length>=14&&c[3].equals("true")&&!c[5].isEmpty()){Row row=new Row(Long.parseLong(c[0]),Integer.parseInt(c[5]),Integer.parseInt(c[6]),Double.parseDouble(c[7]),c[8].isEmpty()?Double.NaN:Double.parseDouble(c[8]));if(!Double.isFinite(row.odo))continue;if(h.rows.size()<500000)h.rows.add(row);h.maxSpeed=Math.max(h.maxSpeed,row.speed);h.maxRpm=Math.max(h.maxRpm,row.rpm);if(row.odo>0){if(Double.isNaN(h.first))h.first=row.odo;h.last=row.odo;}}else if(c[1].equals("GPS")&&c.length>=19){double lat=Double.parseDouble(c[14]),lon=Double.parseDouble(c[15]);if(Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180&&h.gps.size()<20000)h.gps.add(new double[]{lat,lon});}}catch(NumberFormatException ignored){}}}return h;}
}
