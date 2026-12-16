package model.contracts;

import model.Player;

public interface Inspectable {
    boolean inspect(Player target, int framerTargetId);
}
