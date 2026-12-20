package ir.mhdflight.app;
public class AirlineFilterTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        check(AirlineFilter.matches(AirlineFilter.ALL,"Turkish Airlines"));
        check(AirlineFilter.matches(AirlineFilter.ALL,""));
        check(AirlineFilter.matches(AirlineFilter.IRAN,"هواپیمایی ماهان"));
        check(AirlineFilter.matches(AirlineFilter.IRAN,"Iran Air"));
        check(AirlineFilter.matches(AirlineFilter.IRAN,"VRH"));
        check(!AirlineFilter.matches(AirlineFilter.IRAN,"Turkish Airlines"));
        check(!AirlineFilter.matches(AirlineFilter.IRAN,"Ryanair"));
        check(!AirlineFilter.matches(AirlineFilter.IRAN,"نام ناشناخته"));
        check(AirlineFilter.matches(AirlineFilter.key("تابان"),"Taban Air"));
        check(!AirlineFilter.matches(AirlineFilter.key("تابان"),"ماهان"));
        check(AirlineFilter.matches(AirlineFilter.key("Turkish Airlines"),"TURKISH AIRLINES"));
        check(!AirlineFilter.matches(AirlineFilter.key("Turkish Airlines"),"Qatar Airways"));
        check(AirlineFilter.matches(AirlineFilter.IRAN,"نسیم ایر"));
        check(AirlineFilter.matches(AirlineFilter.IRAN,"پويا"));
        System.out.println("Airline filter tests passed");
    }
}
