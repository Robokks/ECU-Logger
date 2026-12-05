import dev.fzconnect.TripMeters;
public class TripMetersTest {
 static void eq(double a,double b){if(!Double.isFinite(a)||Math.abs(a-b)>1e-8)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){TripMeters t=new TripMeters(-1,-1,-1);if(t.reset(1)||t.update(0))throw new AssertionError();t.update(233326);eq(t.km(1),0);eq(t.km(2),0);t.update(233423);eq(t.km(1),9.7);eq(t.km(2),9.7);t.reset(1);t.update(233558);eq(t.km(1),13.5);eq(t.km(2),23.2);t.update(0);eq(t.km(1),13.5);TripMeters restored=new TripMeters(t.latest(),t.baseline(1),t.baseline(2));eq(restored.km(2),23.2);restored.update(100);if(!Double.isNaN(restored.km(1)))throw new AssertionError();System.out.println("Independent trip meter tests passed");}
}
