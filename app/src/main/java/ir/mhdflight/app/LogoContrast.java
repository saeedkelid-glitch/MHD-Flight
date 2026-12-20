package ir.mhdflight.app;

/** Select a contrasting backing tile without recoloring the original airline image. */
final class LogoContrast {
    static final int DARK=0xff202733,LIGHT=0xfff7f8fa;
    private static double linear(double x){x/=255.0;return x<=0.04045?x/12.92:Math.pow((x+0.055)/1.055,2.4);}
    private static double lum(double r,double g,double b){return 0.2126*linear(r)+0.7152*linear(g)+0.0722*linear(b);}
    static boolean hasVisiblePixels(int[] pixels){for(int p:pixels)if((p>>>24)>=32)return true;return false;}
    private static double score(int[] pixels,int bg){
        double r=(bg>>16)&255,g=(bg>>8)&255,b=bg&255,l=lum(r,g,b),sum=0;
        for(int p:pixels){
            double a=(p>>>24)/255.0;if(a<0.125)continue;
            double v=lum(a*((p>>16)&255)+(1-a)*r,a*((p>>8)&255)+(1-a)*g,a*(p&255)+(1-a)*b);
            sum+=a*Math.log((Math.max(l,v)+0.05)/(Math.min(l,v)+0.05));
        }
        return sum;
    }
    static int background(int[] pixels){return score(pixels,DARK)>=score(pixels,LIGHT)?DARK:LIGHT;}
}
