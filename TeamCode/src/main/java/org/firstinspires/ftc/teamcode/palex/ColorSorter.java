package org.firstinspires.ftc.teamcode.palex;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.ColorSensor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name = "ColorSorter")
public class ColorSorter extends OpMode {
    private ColorSensor colorSensor;
    private Servo sorterServo;
    private enum DetectedColor {
        RED,
        BLUE,
        NONE
    }

    private enum SorterState {
        IDLE,
        SORTING,
        RETURNING
    }
    private SorterState state = SorterState.IDLE;
    private static final float MIN_INTENSITY = 0.15f;
    private static final float DOMINANCE_MARGIN = 1.3f;
    private static final double DEBOUNCE_SECONDS = 0.15;
    private static final double SORT_HOLD_SECONDS = 0.5;
    private static final double SERVO_NEUTRAL = 0.5;
    private static final double SERVO_RED = 0.2;
    private static final double SERVO_BLUE = 0.8;
    private ElapsedTime stateTimer = new ElapsedTime();
    private ElapsedTime debounceTimer = new ElapsedTime();
    private DetectedColor rawColor = DetectedColor.NONE;
    private DetectedColor confirmedColor = DetectedColor.NONE;
    private DetectedColor previousColor = DetectedColor.NONE;
    private int redCount = 0;
    private int blueCount = 0;
    private boolean colorConfirmed = false;
    private boolean buttonAPressed = false;
    private String lastAction = "Waiting for piece";

    @Override
    public void init() {

        colorSensor = hardwareMap.get(ColorSensor.class, "color_sensor");
        sorterServo = hardwareMap.get(Servo.class, "sorter_servo");
        sorterServo.setPosition(SERVO_NEUTRAL);
        state = SorterState.IDLE;
        telemetry.addLine("Color Sorter initialized");
        telemetry.update();
    }

    private DetectedColor classifyColor(float r, float g, float b) {
        if (r + g + b < MIN_INTENSITY) {
            return DetectedColor.NONE;
        }
        if (r > g * DOMINANCE_MARGIN &&
                r > b * DOMINANCE_MARGIN) {
            return DetectedColor.RED;
        }
        if (b > r * DOMINANCE_MARGIN &&
                b > g * DOMINANCE_MARGIN) {
            return DetectedColor.BLUE;
        }
        return DetectedColor.NONE;
    }

    @Override
    public void loop() {
        float r = colorSensor.red();
        float g = colorSensor.green();
        float b = colorSensor.blue();
        float a = colorSensor.alpha();

        rawColor = classifyColor(r, g, b);

        if (gamepad1.a && !buttonAPressed) {
            redCount = 0;
            blueCount = 0;
            lastAction = "Counters reset";
        }

        buttonAPressed = gamepad1.a;

        if (rawColor != previousColor) {
            previousColor = rawColor;
            debounceTimer.reset();
            colorConfirmed = false;
        }

        if (!colorConfirmed &&
                rawColor != DetectedColor.NONE &&
                debounceTimer.seconds() >= DEBOUNCE_SECONDS) {

            confirmedColor = rawColor;
            colorConfirmed = true;
        }

        switch (state) {
            case IDLE:
                if (colorConfirmed) {
                    if (confirmedColor == DetectedColor.RED) {
                        sorterServo.setPosition(SERVO_RED);
                        redCount++;
                        lastAction = "RED piece sorted";
                    }

                    else if (confirmedColor == DetectedColor.BLUE) {
                        sorterServo.setPosition(SERVO_BLUE);
                        blueCount++;
                        lastAction = "BLUE piece sorted";
                    }

                    state = SorterState.SORTING;
                    stateTimer.reset();

                    colorConfirmed = false;
                }

                break;

            case SORTING:
                if (stateTimer.seconds() >= SORT_HOLD_SECONDS) {
                    sorterServo.setPosition(SERVO_NEUTRAL);

                    state = SorterState.RETURNING;
                    stateTimer.reset();
                }

                break;

            case RETURNING:
                if (stateTimer.seconds() >= SORT_HOLD_SECONDS) {
                    state = SorterState.IDLE;
                    confirmedColor = DetectedColor.NONE;
                    previousColor = DetectedColor.NONE;
                    lastAction = "Ready for next piece";
                }

                break;
        }

        // Telemetry
        telemetry.addData("Red", r);
        telemetry.addData("Green", g);
        telemetry.addData("Blue", b);
        telemetry.addData("Alpha", a);

        telemetry.addData("Raw Color", rawColor);
        telemetry.addData("Confirmed Color", confirmedColor);
        telemetry.addData("Sorter State", state);
        telemetry.addData("RED Count", redCount);
        telemetry.addData("BLUE Count", blueCount);
        telemetry.addData("Last Action", lastAction);

        telemetry.update();
    }

    @Override
    public void stop() {
        sorterServo.setPosition(SERVO_NEUTRAL);
    }
}