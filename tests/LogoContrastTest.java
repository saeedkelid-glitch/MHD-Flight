package ir.mhdflight.app;
public class LogoContrastTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        check(LogoContrast.background(new int[]{0,0xffffffff,0x80ffffff})==LogoContrast.DARK);
        check(LogoContrast.background(new int[]{0,0xff000000,0x80000000})==LogoContrast.LIGHT);
        check(LogoContrast.background(new int[]{0,0xff001e66})==LogoContrast.LIGHT);
        check(LogoContrast.hasVisiblePixels(new int[]{0,0xffffffff}));
        check(!LogoContrast.hasVisiblePixels(new int[]{0,0x01ffffff}));
        System.out.println("Logo contrast tests passed");
    }
}
