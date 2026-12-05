package dev.fzconnect;
/** Distance from the CCU odometer in tenths of a kilometre. No fabricated zeros. */
public final class TripMeters {
 public static final long UNSET=-1;
 private long latest,one,two;
 public TripMeters(long latest,long one,long two){this.latest=latest;this.one=one;this.two=two;}
 public boolean update(long odo){if(odo<=0||odo==latest)return false;latest=odo;if(one==UNSET)one=odo;if(two==UNSET)two=odo;return true;}
 public boolean reset(int trip){if(latest<=0)return false;if(trip==1)one=latest;else if(trip==2)two=latest;else return false;return true;}
 public long latest(){return latest;}public long baseline(int trip){return trip==1?one:two;}
 public double km(int trip){long b=baseline(trip);return latest>0&&b>0&&latest>=b?(latest-b)/10.0:Double.NaN;}
}
