package dev.fzconnect;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.graphics.Color;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;
import java.util.*;
public final class MapsActivity extends Activity {
 @Override public void onCreate(Bundle state){super.onCreate(state);LinearLayout root=new LinearLayout(this);root.setOrientation(1);Button close=new Button(this);close.setText("Back to ride");close.setOnClickListener(v->finish());root.addView(close);FrameLayout map=new FrameLayout(this);map.setId(39172);root.addView(map,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);MapFragment frag=(MapFragment)getFragmentManager().findFragmentById(39172);if(frag==null){frag=MapFragment.newInstance();getFragmentManager().beginTransaction().replace(39172,frag).commit();}double[] a=getIntent().getDoubleArrayExtra("route");frag.getMapAsync(g->{if(a==null||a.length<2)return;ArrayList<LatLng> pts=new ArrayList<>();LatLngBounds.Builder bounds=new LatLngBounds.Builder();for(int i=0;i+1<a.length;i+=2){LatLng p=new LatLng(a[i],a[i+1]);pts.add(p);bounds.include(p);}if(pts.isEmpty())return;g.addPolyline(new PolylineOptions().addAll(pts).color(Color.rgb(12,143,112)).width(9));g.addMarker(new MarkerOptions().position(pts.get(0)).title("Start"));g.addMarker(new MarkerOptions().position(pts.get(pts.size()-1)).title("End"));g.getUiSettings().setZoomControlsEnabled(true);if(pts.size()==1||pts.get(0).equals(pts.get(pts.size()-1))&&pts.stream().allMatch(p->p.equals(pts.get(0))))g.moveCamera(CameraUpdateFactory.newLatLngZoom(pts.get(0),16));else map.post(()->{try{g.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(),64));}catch(Exception e){g.moveCamera(CameraUpdateFactory.newLatLngZoom(pts.get(0),14));}});});}
}
