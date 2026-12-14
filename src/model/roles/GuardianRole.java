package model.roles;

import model.NightAction;
import model.NightState;
import model.Player;
import model.contracts.NightActionable;
import model.enums.ActionType;
import model.enums.Faction;
import model.enums.RoleType;

public class GuardianRole extends Role implements NightActionable {
    private int currentTargetId;
    private int previousTargetId;
    private boolean actionLocked;

    public GuardianRole() {
        super(RoleType.GUARDIAN, Faction.HERO);
        this.currentTargetId = -1;
        this.previousTargetId = -1;
        this.actionLocked = false;
    }

    @Override
    public ActionType getNightAction() {
        return ActionType.PROTECT;
    }

    @Override
    public boolean canTargetSelf() {
        return true;
    }

    @Override
    public boolean canRepeatConsecutiveTarget() {
        return false;
    }

    @Override
    public boolean executeNightAction(NightState nightState, NightAction action, Player target) {
        if (nightState == null || target == null || actionLocked) {
            return false;
        }
        if (!canRepeatConsecutiveTarget() && target.getId() == previousTargetId) {
            return false;
        }
        nightState.setGuardianTargetId(target.getId());
        this.currentTargetId = target.getId();
        this.actionLocked = true;
        return true;
    }

    @Override
    public void onNightEnd() {
        this.previousTargetId = this.currentTargetId;
        this.currentTargetId = -1;
        this.actionLocked = false;
    }
}
