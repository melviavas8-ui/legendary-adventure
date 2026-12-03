package klodovka.klaifmvp.automation;

import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;

public interface AutomationOwner {

    default String automationId() {
        return this.getClass().getSimpleName();
    }

    default void onAutomationRevoked(RevocationReason revocationReason) {
    }
}
