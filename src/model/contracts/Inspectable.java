package model.contracts;

import model.Player;
import model.enums.RoleType;

public interface Inspectable {
    boolean inspect(Player target, int framerTargetId);

    default RoleType inspectRole(Player target, int framerTargetId) {
        if (target == null || target.getRole() == null) {
            return null;
        }
        return inspect(target, framerTargetId) ? RoleType.WEREWOLF : target.getRole().getRoleType();
    }
}
