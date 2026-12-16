package model.roles;

import model.NightAction;
import model.NightState;
import model.Player;
import model.contracts.DeathTriggerable;
import model.contracts.NightActionable;
import model.enums.ActionType;
import model.enums.Faction;
import model.enums.RoleType;

public class HunterRole extends Role implements NightActionable, DeathTriggerable {
    private int markedTargetId;

    public HunterRole() {
        super(RoleType.HUNTER, Faction.HERO);
        this.markedTargetId = -1;
    }

    @Override
    public ActionType getNightAction() {
        return ActionType.MARK;
    }

    @Override
    public boolean executeNightAction(NightState nightState, NightAction action, Player target) {
        if (target == null) {
            return false;
        }
        this.markedTargetId = target.getId();
        return true;
    }

    @Override
    public int onEliminated() {
        int targetId = this.markedTargetId;
        this.markedTargetId = -1;
        return targetId;
    }

    @Override
    public void onNightStart() {
        clearMarkedTarget();
    }

    public int getMarkedTargetId() {
        return markedTargetId;
    }

    public void clearMarkedTarget() {
        this.markedTargetId = -1;
    }
}
