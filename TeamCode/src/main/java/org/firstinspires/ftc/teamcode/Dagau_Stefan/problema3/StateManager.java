package org.firstinspires.ftc.teamcode.Dagau_Stefan.problema3;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.NormalizedRGBA;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Util;

public class StateManager {
    public enum States {
        NEUTRAL,
        SORTING,
        DETECTING,
        RESETING,
        CHECKING_IF_OBJECT_PRESENT
    }

    // State
    private States state = States.NEUTRAL;

    // Color detection
    private Settings.DetectedColors newColor = Settings.DetectedColors.UNKNOWN;
    private Settings.DetectedColors confirmedColor = Settings.DetectedColors.UNKNOWN;

    // Timers
    private final ElapsedTime sortingTimer = new ElapsedTime();
    private final ElapsedTime objectRemovedTimer = new ElapsedTime();
    private final ElapsedTime debounceTimer = new ElapsedTime();

    //Object counters
    private int redCount = 0;
    private int blueCount = 0;
    private int tries = 0;

    //Detection counters
    private int redDetected;
    private int blueDetected;
    private int unknownDetected;

    // Flags
    private boolean reseted = false;

    public void init(HardwareMap hwmap) {
        Components.init(hwmap);
    }

    public void checkIfObjectPresent() {

        //reset the timer until its NEUTRAL
        if (state != States.NEUTRAL) {
            return;
        }

        //check if a object has been introduced (does not save data, only checks if a object is now pressent)
        NormalizedRGBA rawcolor = Components.getNormRGBA();
        newColor = Components.classifyColor(rawcolor);

        if (newColor != Settings.DetectedColors.UNKNOWN && state != States.DETECTING) {
            state = States.DETECTING;
            redDetected = 0;
            blueDetected = 0;
            unknownDetected = 0;
            debounceTimer.reset();
        }
    }

    public void checkIfReseting(boolean event) {
        if (event && !reseted) {
            state = States.RESETING;
            reseted = true;
        }
        //if it has reseted, check until the event is 'false' and turn it to true to turn back reseted into false
        if (!event) {
            reseted = false;
        }
    }

    public void startAction() {
        //does an action based on its state
        switch (state) {
            case RESETING: {
                //reset everything and return to CHECKING_IF_OBJECT_PRESENT state so we can check if
                //there is an object that needs to be sorted or not.
                Components.changeServoPos(Settings.DetectedColors.UNKNOWN);
                debounceTimer.reset();
                sortingTimer.reset();
                objectRemovedTimer.reset();
                newColor = Settings.DetectedColors.UNKNOWN;
                state = States.NEUTRAL;
                tries = 0;
                blueCount = 0;
                redCount = 0;
                redDetected = 0;
                blueDetected = 0;
                unknownDetected = 0;
                break;
            }
            case SORTING: {
                //start sorting, after a period of time change to CHECKING_IF_OBJECT_PRESENT state
                if (sortingTimer.seconds() >= Settings.SORT_HOLD_SECONDS) {
                    state = States.CHECKING_IF_OBJECT_PRESENT;
                    Components.changeServoPos(Settings.DetectedColors.UNKNOWN);
                    objectRemovedTimer.reset();
                }
                break;
            }
            case CHECKING_IF_OBJECT_PRESENT: {
                //check if the object has been removed.

                //after 3 (or more if it happens) tries, restart sorting.
                if (tries >= Settings.TRIES) {
                    tries = 0;
                    state = States.SORTING;
                    Components.changeServoPos(confirmedColor);
                    sortingTimer.reset();
                    return;
                }

                NormalizedRGBA rawcolor = Components.getNormRGBA();
                newColor = Components.classifyColor(rawcolor);

                //verify if it has been unknown for a period of time, otherwise add 1 to tries
                if (newColor == Settings.DetectedColors.UNKNOWN) {

                    if (objectRemovedTimer.seconds() >= Settings.OBJECT_REMOVED_VERIFICATION) {
                        state = States.NEUTRAL;
                        addColorObject(confirmedColor);
                        confirmedColor = Settings.DetectedColors.UNKNOWN;
                        newColor = Settings.DetectedColors.UNKNOWN;
                        tries = 0;
                    }
                } else {
                    tries++;
                    objectRemovedTimer.reset();
                }
                break;
            }
            case DETECTING: {
                NormalizedRGBA rawcolor = Components.getNormRGBA();
                newColor = Components.classifyColor(rawcolor);
                
                addDetectedColor(newColor);

                if (!(debounceTimer.seconds() >= Settings.DEBOUNCE_SECONDS)) {
                    return;
                }

                confirmedColor = identifyColor();

                //if it has been unknown for a period of time, set the state as neutral. (aka the object was removed)
                if (confirmedColor == Settings.DetectedColors.UNKNOWN) {
                    state = States.NEUTRAL;
                    debounceTimer.reset();
                }
                else {
                    state = States.SORTING;
                    debounceTimer.reset();
                    sortingTimer.reset();
                }
            }
        }
    }

    private void addColorObject(Settings.DetectedColors color) {
        if (color == Settings.DetectedColors.RED) redCount++;
        else blueCount++;
        Components.changeServoPos(color);
    }

    private void addDetectedColor(Settings.DetectedColors color) {
        if (color == Settings.DetectedColors.UNKNOWN) unknownDetected++;
        else if (color == Settings.DetectedColors.RED) redDetected++;
        else blueDetected++;
    }

    private Settings.DetectedColors identifyColor() {
        int dominantColor = Utils.largestNumber3(redDetected, blueDetected, unknownDetected);
        double relativeDiffrence = Utils.calculateRelativeDiffrence(redDetected, blueDetected, unknownDetected);

        if (relativeDiffrence >= Settings.DOMINANT_MARGIN) {
            if (dominantColor == redDetected) return Settings.DetectedColors.RED;
            else if (dominantColor == blueDetected) return Settings.DetectedColors.BLUE;
            else return Settings.DetectedColors.UNKNOWN;
        }
        else return Settings.DetectedColors.UNKNOWN;
    }

    //telemetry stuff
    public int getRedCount(){
        return redCount;
    }

    public int getBlueCount() {
        return blueCount;

    }public States getState() {
        return state;
    }

    public Settings.DetectedColors getRawColor() {
        return newColor;
    }

    public Settings.DetectedColors getConfirmedColor() {
        return confirmedColor;
    }
}