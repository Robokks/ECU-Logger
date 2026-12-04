package dev.fzconnect;
import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import java.io.*;
import java.util.*;

public final class CaptureService extends Service {
 static CaptureService active;
 static final String CONNECT="connect", STOP="stop";
 static final UUID UART=UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e"),TX=UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e"),CCC=UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
 final Handler h=new Handler(Looper.getMainLooper());
 BluetoothGatt gatt;BluetoothDevice device;boolean subscribed,recording,gpsEnabled,discoverStarted,stopping;
 String connection="Disconnected",lastHex="";long lastPrimary,packets,bad,gaps,lastCounter=-1;int logRows,maxSpeed,maxRpm;
 double startOdo=Double.NaN,lastOdo=Double.NaN;Protocol.Sample sample;byte[] primary;
 File current;BufferedWriter writer;LocationManager lm;Location fix;final ArrayList<Location> route=new ArrayList<>();final ArrayList<float[]> trend=new ArrayList<>();long trendAt;
 @Override public void onCreate(){super.onCreate();active=this;lm=(LocationManager)getSystemService(LOCATION_SERVICE);NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("ecu_capture","ECU ride recording",NotificationManager.IMPORTANCE_LOW));}
 @Override public IBinder onBind(Intent i){return null;}
 boolean has(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
 Notification notice(){Intent open=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,1,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,CaptureService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);return new Notification.Builder(this,"ecu_capture").setSmallIcon(R.drawable.ic_ecu).setContentTitle(recording?"ECU Logger · recording":"ECU Logger · connected device").setContentText(connection+(recording?" · "+logRows+" rows":"")).setContentIntent(pi).addAction(new Notification.Action.Builder(null,"Disconnect / stop",stop).build()).setOngoing(true).setOnlyAlertOnce(true).build();}
 void foreground(boolean location){int type=ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE;if(location&&has(Manifest.permission.ACCESS_FINE_LOCATION))type|=ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;startForeground(781,notice(),type);}
 void notifyState(){getSystemService(NotificationManager.class).notify(781,notice());}
 @Override public int onStartCommand(Intent i,int flags,int id){if(i==null){stopSelf();return START_NOT_STICKY;}if(STOP.equals(i.getAction())){shutdown();return START_NOT_STICKY;}if(CONNECT.equals(i.getAction())){try{foreground(false);String address=i.getStringExtra("address");if(!has(Manifest.permission.BLUETOOTH_CONNECT)||address==null)throw new SecurityException("Bluetooth permission");BluetoothManager m=getSystemService(BluetoothManager.class);device=m.getAdapter().getRemoteDevice(address);stopping=false;closeGatt();openGatt();}catch(Exception ex){connection="Unable to start BLE service";shutdown();}}return START_NOT_STICKY;}
 void openGatt(){if(stopping||device==null||gatt!=null)return;connection="Connecting";lastPrimary=0;lastCounter=-1;try{gatt=device.connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);if(gatt==null)retry();}catch(Exception e){connection="Connection failed";retry();}notifyState();}
 void retry(){h.postDelayed(()->{if(!stopping&&gatt==null)openGatt();},2500);}
 void closeGatt(){BluetoothGatt g=gatt;gatt=null;subscribed=false;lastPrimary=0;lastCounter=-1;discoverStarted=false;if(g!=null){try{g.disconnect();}catch(Exception ignored){}try{g.close();}catch(Exception ignored){}}}
 void fail(BluetoothGatt g,String reason){if(g!=gatt)return;connection=reason;closeGatt();notifyState();retry();}
 void discover(BluetoothGatt g){if(g!=gatt||discoverStarted)return;discoverStarted=true;connection="Discovering services";try{if(!g.discoverServices())fail(g,"Service discovery failed");}catch(Exception e){fail(g,"Discovery failed");}}
 final BluetoothGattCallback callback=new BluetoothGattCallback(){
 @Override public void onConnectionStateChange(BluetoothGatt g,int code,int state){h.post(()->{if(g!=gatt)return;if(code!=0||state==BluetoothProfile.STATE_DISCONNECTED){fail(g,"Disconnected ("+code+")");return;}if(state==BluetoothProfile.STATE_CONNECTED){try{if(!g.requestMtu(247))discover(g);else h.postDelayed(()->discover(g),2500);}catch(Exception e){discover(g);}}});}
 @Override public void onMtuChanged(BluetoothGatt g,int mtu,int status){h.post(()->discover(g));}
 @Override public void onServicesDiscovered(BluetoothGatt g,int code){h.post(()->{if(g!=gatt)return;if(code!=0){fail(g,"Discovery failed");return;}try{BluetoothGattService s=g.getService(UART);BluetoothGattCharacteristic c=s==null?null:s.getCharacteristic(TX);BluetoothGattDescriptor d=c==null?null:c.getDescriptor(CCC);if(d==null||!g.setCharacteristicNotification(c,true)){fail(g,"UART unavailable");return;}if(Build.VERSION.SDK_INT>=33){if(g.writeDescriptor(d,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)!=BluetoothStatusCodes.SUCCESS)fail(g,"Subscription failed");}else{d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);if(!g.writeDescriptor(d))fail(g,"Subscription failed");}}catch(Exception e){fail(g,"Subscription failed");}});}
 @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int code){h.post(()->{if(g!=gatt)return;if(code==0){subscribed=true;connection="Subscribed";notifyState();}else fail(g,"Subscription rejected");});}
 @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){if(TX.equals(c.getUuid())){byte[] b=value.clone();h.post(()->{if(g==gatt)receive(b);});}}
 @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){if(Build.VERSION.SDK_INT<33&&TX.equals(c.getUuid())&&c.getValue()!=null){byte[] b=c.getValue().clone();h.post(()->{if(g==gatt)receive(b);});}}
 };
 void receive(byte[] b){packets++;boolean ok=Protocol.valid(b);if(!ok)bad++;lastHex=Protocol.hex(b);boolean main=Protocol.primary(b);if(main){sample=new Protocol.Sample(b);primary=b;lastPrimary=SystemClock.elapsedRealtime();int counter=Protocol.u(b,45);if(lastCounter>=0){int d=(counter-(int)lastCounter)&255;if(d>1)gaps+=d-1;}lastCounter=counter;if(lastPrimary-trendAt>=200){trendAt=lastPrimary;trend.add(new float[]{sample.speed,sample.rpm});if(trend.size()>600)trend.remove(0);}if(recording){maxSpeed=Math.max(maxSpeed,sample.speed);maxRpm=Math.max(maxRpm,sample.rpm);if(sample.odo>0){if(Double.isNaN(startOdo))startOdo=sample.odo;lastOdo=sample.odo;}}}if(recording){String[] c=new String[19];Arrays.fill(c,"");c[0]=Long.toString(System.currentTimeMillis());c[1]="BLE";c[2]=b.length==0?"":Integer.toString(Protocol.u(b,0));c[3]=Boolean.toString(ok);c[4]=lastHex;if(main){c[5]=""+sample.rpm;c[6]=""+sample.speed;c[7]=""+sample.odo;c[8]=sample.voltageRaw==0?"":Double.toString(sample.voltage);c[9]=""+sample.engineTemp;c[10]=""+sample.airTemp;c[11]=""+sample.gear;c[12]=""+sample.switches;c[13]=String.format(Locale.US,"%04X",sample.dtc);}write(String.join(",",c));}}
 boolean startCapture(boolean gps){if(recording)return true;try{File dir=new File(getFilesDir(),"rides");if(!dir.exists()&&!dir.mkdirs())throw new IOException();current=new File(dir,"ride_"+System.currentTimeMillis()+".csv");writer=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(current),java.nio.charset.StandardCharsets.UTF_8));writer.write("epoch_ms,source,packet_id,checksum_ok,raw_hex,rpm,speed_kmh,odo_km,voltage_candidate,engine_temp_candidate,air_temp_candidate,gear_raw,switch_raw,dtc_candidate_hex,latitude,longitude,gps_accuracy_m,gps_speed_mps,gps_altitude_m\n");recording=true;logRows=0;maxSpeed=maxRpm=0;startOdo=lastOdo=Double.NaN;route.clear();fix=null;setGps(gps);notifyState();return true;}catch(Exception ex){stopCapture();return false;}}
 void write(String line){try{if(writer!=null){writer.write(line);writer.newLine();if(++logRows%20==0)writer.flush();}}catch(IOException ex){connection="Storage error";stopCapture();}}
 void stopCapture(){recording=false;gpsEnabled=false;try{lm.removeUpdates(listener);}catch(Exception ignored){}if(writer!=null){try{writer.close();}catch(Exception ignored){}writer=null;}if(!stopping){try{foreground(false);}catch(Exception ignored){}notifyState();}}
 void setGps(boolean on){gpsEnabled=false;try{lm.removeUpdates(listener);}catch(Exception ignored){}if(on&&recording&&has(Manifest.permission.ACCESS_FINE_LOCATION)){try{foreground(true);lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,listener,Looper.getMainLooper());gpsEnabled=true;}catch(Exception e){gpsEnabled=false;}}}
 final LocationListener listener=new LocationListener(){public void onLocationChanged(Location l){if(!recording||!gpsEnabled)return;fix=new Location(l);if(route.size()>=20000)route.remove(0);route.add(fix);String[] c=new String[19];Arrays.fill(c,"");c[0]=""+l.getTime();c[1]="GPS";c[14]=""+l.getLatitude();c[15]=""+l.getLongitude();c[16]=""+l.getAccuracy();c[17]=l.hasSpeed()?""+l.getSpeed():"";c[18]=l.hasAltitude()?""+l.getAltitude():"";write(String.join(",",c));}};
 void shutdown(){stopping=true;h.removeCallbacksAndMessages(null);stopCapture();closeGatt();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
 @Override public void onDestroy(){stopping=true;h.removeCallbacksAndMessages(null);stopCapture();closeGatt();if(active==this)active=null;super.onDestroy();}
}
