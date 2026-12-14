package model.contracts;

import model.NightAction;
import model.NightState;
import model.Player;

public interface NightActionable {
    boolean executeNightAction(NightState nightState, NightAction action, Player target);
}
