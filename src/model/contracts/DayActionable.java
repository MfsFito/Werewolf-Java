package model.contracts;

import model.GameState;
import model.Player;

public interface DayActionable {
    boolean executeDayAction(GameState gameState, Player actor, Player target);
}
