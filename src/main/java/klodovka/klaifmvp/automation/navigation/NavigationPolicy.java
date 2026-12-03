package klodovka.klaifmvp.automation.navigation;

public record NavigationPolicy(boolean allowBreak, boolean allowPlace, boolean allowSprint, boolean scanDroppedItems, int mineSearchRadius, boolean allowInteract, boolean fastMining, boolean protectClimbables, boolean strictBreakWhitelist, boolean rotateView) {

    public static NavigationPolicy mining() {
        return new NavigationPolicy(true, true, true, true, 0, true, false, true, false, true);
    }

    public static NavigationPolicy walking() {
        return new NavigationPolicy(false, false, true, false, 0, true, false, true, false, true);
    }

    public NavigationPolicy(
        boolean allowBreak, 
        boolean allowPlace, 
        boolean allowSprint, 
        boolean scanDroppedItems, 
        int mineSearchRadius, 
        boolean allowInteract, 
        boolean fastMining, 
        boolean protectClimbables, 
        boolean strictBreakWhitelist, 
        boolean rotateView) {
        mineSearchRadius = Math.max(0, mineSearchRadius);
        this.allowBreak = allowBreak;
        this.allowPlace = allowPlace;
        this.allowSprint = allowSprint;
        this.scanDroppedItems = scanDroppedItems;
        this.mineSearchRadius = mineSearchRadius;
        this.allowInteract = allowInteract;
        this.fastMining = fastMining;
        this.protectClimbables = protectClimbables;
        this.strictBreakWhitelist = strictBreakWhitelist;
        this.rotateView = rotateView;
    }

    public static NavigationPolicy breakingOnly() {
        return new NavigationPolicy(true, false, true, false, 15, false, true, true, true, true);
    }

    public NavigationPolicy withViewRotation(boolean rotateView) {
        return new NavigationPolicy(
            this.allowBreak, 
            this.allowPlace, 
            this.allowSprint, 
            this.scanDroppedItems, 
            this.mineSearchRadius, 
            this.allowInteract, 
            this.fastMining, 
            this.protectClimbables, 
            this.strictBreakWhitelist, 
            rotateView);
    }
}
