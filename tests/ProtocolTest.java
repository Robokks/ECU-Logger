import dev.fzconnect.Protocol;
public class ProtocolTest {
 public static void main(String[] args){byte[] b=new byte[47];b[0]=85;b[1]=2;b[3]=1;b[4]=33;b[5]=5;b[6]=(byte)220;b[7]=42;b[11]=(byte)190;b[13]=14;b[19]=90;b[20]=55;b[23]=(byte)185;b[24]=(byte)128;b[42]=3;b[43]=(byte)143;b[44]=110;int sum=0;for(byte x:b)sum+=x&255;b[46]=(byte)-sum;
 Protocol.Sample s=new Protocol.Sample(b);if(s.rpm!=1500||s.speed!=42||s.odo!=23332.6||Math.abs(s.voltage-13.916015625)>0.00001||s.gear!=128||s.engineTemp!=60)throw new AssertionError();b[7]++;if(Protocol.primary(b))throw new AssertionError("bad checksum accepted");System.out.println("Protocol tests passed");}
}
