public class Utilidades {
    public static String[] generarHeaders(int n) {
        String[] h = new String[n];
        for (int i = 0; i < n-1; i++) h[i] = "v" + (i+1);
        h[n-1] = "Sol";
        return h;
    }
}


