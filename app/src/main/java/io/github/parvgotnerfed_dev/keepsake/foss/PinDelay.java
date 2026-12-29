package io.github.parvgotnerfed_dev.keepsake.foss;

final class PinDelay {
    static long millis(int failures){
        if(failures<5)return 0;
        return Math.min(86400000L,60000L << Math.min(11,failures-5));
    }
    static String message(long remaining){
        long minutes=(remaining+59999)/60000;
        return "Too many incorrect PINs. Try again in "+minutes+(minutes==1?" minute.":" minutes.");
    }
}
