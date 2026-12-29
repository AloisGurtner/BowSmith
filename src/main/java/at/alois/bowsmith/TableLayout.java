package at.alois.bowsmith;

final class TableLayout {
    static final int SIZE=27, BOW=4, HELP=8;
    private static final int[] SOCKETS={19,20,24,25};
    static int position(int socket) { return SOCKETS[socket]; }
    static int socket(int raw) {
        for(int i=0;i<SOCKETS.length;i++) if(SOCKETS[i]==raw) return i;
        return -1;
    }
    static boolean background(int raw) {
        return raw>=0 && raw<SIZE && raw!=HELP && raw!=BOW && socket(raw)<0;
    }
}
