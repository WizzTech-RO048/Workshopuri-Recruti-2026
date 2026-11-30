package org.firstinspires.ftc.teamcode.Dagau_Stefan.problema3;

public class Utils {

    public static int largestNumber3(int a, int b, int c) {
        if (a >= b && a >= c) {
            return a;
        } else if (b >= a && b >= c) {
            return b;
        } return c;
    }

    public static int secondLargestNumber3(int a, int b, int c) {
        int largest = largestNumber3(a, b, c);

        if (largest == a) return largestNumber3(b, c, Integer.MIN_VALUE);
        else if (largest == b) return largestNumber3(a, c, Integer.MIN_VALUE);
        else return largestNumber3(a, b, Integer.MIN_VALUE);
    }
    
    public static double calculateRelativeDiffrence(int red, int blue, int unknown) {
        int largest = largestNumber3(red, blue, unknown);
        int secondLargest = secondLargestNumber3(red, blue, unknown);

        return 1.0*(largest-secondLargest)/largest; //multiply with 1.0 to convert it to double automatically.
    }
}
