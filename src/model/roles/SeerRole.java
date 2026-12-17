package model.roles;

import model.NightAction;
import model.NightState;
import model.Player;
import model.contracts.Inspectable;
import model.contracts.NightActionable;
import model.enums.ActionType;
import model.enums.Faction;
import model.enums.RoleType;

public class SeerRole extends Role implements NightActionable, Inspectable {
    private boolean actionUsedTonight;

    public SeerRole() {
        super(RoleType.SEER, Faction.HERO);
        this.actionUsedTonight = false;
    }

    @Override
    public ActionType getNightAction() {
        return ActionType.INSPECT;
    }

    @Override
    public boolean executeNightAction(NightState nightState, NightAction action, Player target) {
        if (target == null || actionUsedTonight) {
            return false;
        }
        this.actionUsedTonight = true;
        return true;
    }

    @Override
    public void onNightEnd() {
        this.actionUsedTonight = false;
    }

    @Override
    public boolean inspect(Player target, int framerTargetId) {
        return inspectRole(target, framerTargetId) == RoleType.WEREWOLF;
    }

    @Override
    public RoleType inspectRole(Player target, int framerTargetId) {
        if (target == null || target.getRole() == null) {
            return null;
        }
        if (target.getId() == framerTargetId) {
            return RoleType.WEREWOLF;
        }
        return target.getRole().getRoleType();
    }
}
