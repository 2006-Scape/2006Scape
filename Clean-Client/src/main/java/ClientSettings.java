
import java.math.BigInteger;

public class ClientSettings {

    public static final String SERVER_HOST = "server.2006scape.org";
    public static final int SERVER_WORLD = 1;
    public static final boolean SINGLE_ONDEMAND = true;
    public static final String SERVER_NAME = "2006Scape";
    public static final BigInteger RSA_MODULUS = new BigInteger("91553247461173033466542043374346300088148707506479543786501537350363031301992107112953015516557748875487935404852620239974482067336878286174236183516364787082711186740254168914127361643305190640280157664988536979163450791820893999053469529344247707567448479470137716627440246788713008490213212272520901741443");
    public static final BigInteger RSA_EXPONENT = new BigInteger("65537");

    public static int getWorldPort(int portOffset) {
        return (SERVER_WORLD == 1) ? (43594 + portOffset) : (43596 + SERVER_WORLD + portOffset);
    }

    public static int getOnDemandPort(int portOffset) {
        return (SINGLE_ONDEMAND || (SERVER_WORLD == 1)) ? 43594 : getWorldPort(portOffset);
    }

}
