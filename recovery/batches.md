# Class review batches

Reviewed naming/structure status: subsystem/type contracts, exact metadata references and full compiler coverage.
Group by package as a starting point; merge tightly coupled packages.
Ambiguous scalar locals are preserved in name-audit.json; anonymous/compiler-generated class identities are checked against the original JAR.

## Batch 1 — `klodovka.klaifmvp` (1 classes)

- [x] `DaamkyClient` — `src/main/java/klodovka/klaifmvp/DaamkyClient.java`

## Batch 2 — `klodovka.klaifmvp.account` (9 classes)

- [x] `MicrosoftLogin` — `src/main/java/klodovka/klaifmvp/account/MicrosoftLogin.java`
- [x] `Prompt` — `src/main/java/klodovka/klaifmvp/account/MicrosoftLogin.java`
- [x] `Session` — `src/main/java/klodovka/klaifmvp/account/MicrosoftLogin.java`
- [x] `AccountServices` — `src/main/java/klodovka/klaifmvp/account/AccountServices.java`
- [x] `Prepared` — `src/main/java/klodovka/klaifmvp/account/AccountServices.java`
- [x] `AccountSwitcher` — `src/main/java/klodovka/klaifmvp/account/AccountSwitcher.java`
- [x] `AccountProfiles` — `src/main/java/klodovka/klaifmvp/account/AccountProfiles.java`
- [x] `Profile` — `src/main/java/klodovka/klaifmvp/account/AccountProfiles.java`
- [x] `MicrosoftCredentialStore` — `src/main/java/klodovka/klaifmvp/account/MicrosoftCredentialStore.java`

## Batch 3 — `klodovka.klaifmvp.account.auth` (9 classes)

- [x] `MicrosoftAuthApi` — `src/main/java/klodovka/klaifmvp/account/auth/MicrosoftAuthApi.java`
- [x] `AuthJson` — `src/main/java/klodovka/klaifmvp/account/auth/AuthJson.java`
- [x] `MicrosoftAuthConfig` — `src/main/java/klodovka/klaifmvp/account/auth/MicrosoftAuthConfig.java`
- [x] `AuthenticationException` — `src/main/java/klodovka/klaifmvp/account/auth/AuthenticationException.java`
- [x] `FriendlyAuthException` — `src/main/java/klodovka/klaifmvp/account/auth/FriendlyAuthException.java`
- [x] `XboxToken` — `src/main/java/klodovka/klaifmvp/account/auth/XboxToken.java`
- [x] `DeviceCode` — `src/main/java/klodovka/klaifmvp/account/auth/DeviceCode.java`
- [x] `MinecraftProfile` — `src/main/java/klodovka/klaifmvp/account/auth/MinecraftProfile.java`
- [x] `OAuthTokens` — `src/main/java/klodovka/klaifmvp/account/auth/OAuthTokens.java`

## Batch 4 — `klodovka.klaifmvp.animation` (14 classes)

- [x] `Animation` — `src/main/java/klodovka/klaifmvp/animation/Animation.java`
- [x] `Easing` — `src/main/java/klodovka/klaifmvp/animation/Animation.java`
- [x] `HermiteAnimation` — `src/main/java/klodovka/klaifmvp/animation/HermiteAnimation.java`
- [x] `Sample` — `src/main/java/klodovka/klaifmvp/animation/HermiteAnimation.java`
- [x] `HudVisibilityAnimation` — `src/main/java/klodovka/klaifmvp/animation/HudVisibilityAnimation.java`
- [x] `CriticalDampedSpring` — `src/main/java/klodovka/klaifmvp/animation/CriticalDampedSpring.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/animation/CriticalDampedSpring.java`
- [x] `SpringAnimation` — `src/main/java/klodovka/klaifmvp/animation/SpringAnimation.java`
- [x] `AuctionScreenAnimation` — `src/main/java/klodovka/klaifmvp/animation/AuctionScreenAnimation.java`
- [x] `OpenAnimation` — `src/main/java/klodovka/klaifmvp/animation/OpenAnimation.java`
- [x] `ExponentialAnimation` — `src/main/java/klodovka/klaifmvp/animation/ExponentialAnimation.java`
- [x] `ScreenTransitionAnimation` — `src/main/java/klodovka/klaifmvp/animation/ScreenTransitionAnimation.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/animation/ScreenTransitionAnimation.java`
- [x] `AnimationClock` — `src/main/java/klodovka/klaifmvp/animation/AnimationClock.java`

## Batch 5 — `klodovka.klaifmvp.api` (8 classes)

- [x] `ContainerAccess` — `src/main/java/klodovka/klaifmvp/api/ContainerAccess.java`
- [x] `GuiAccess` — `src/main/java/klodovka/klaifmvp/api/GuiAccess.java`
- [x] `MinecraftAccess` — `src/main/java/klodovka/klaifmvp/api/MinecraftAccess.java`
- [x] `NetworkAccess` — `src/main/java/klodovka/klaifmvp/api/NetworkAccess.java`
- [x] `PlayerAccess` — `src/main/java/klodovka/klaifmvp/api/PlayerAccess.java`
- [x] `ScreenAccess` — `src/main/java/klodovka/klaifmvp/api/ScreenAccess.java`
- [x] `WorldAccess` — `src/main/java/klodovka/klaifmvp/api/WorldAccess.java`
- [x] `WorldRenderAccess` — `src/main/java/klodovka/klaifmvp/api/WorldRenderAccess.java`

## Batch 6 — `klodovka.klaifmvp.applause` (9 classes)

- [x] `ApplauseFootPose` — `src/main/java/klodovka/klaifmvp/applause/ApplauseFootPose.java`
- [x] `Foot` — `src/main/java/klodovka/klaifmvp/applause/ApplauseFootPose.java`
- [x] `ApplauseHandsLayer` — `src/main/java/klodovka/klaifmvp/applause/ApplauseHandsLayer.java`
- [x] `ApplauseArmPose` — `src/main/java/klodovka/klaifmvp/applause/ApplauseArmPose.java`
- [x] `ApplauseHitTracker` — `src/main/java/klodovka/klaifmvp/applause/ApplauseHitTracker.java`
- [x] `ApplausePose` — `src/main/java/klodovka/klaifmvp/applause/ApplausePose.java`
- [x] `Pose` — `src/main/java/klodovka/klaifmvp/applause/ApplausePose.java`
- [x] `ApplauseFrames` — `src/main/java/klodovka/klaifmvp/applause/ApplauseFrames.java`
- [x] `Frame` — `src/main/java/klodovka/klaifmvp/applause/ApplauseFrames.java`

## Batch 7 — `klodovka.klaifmvp.autobuy` (29 classes)

- [x] `Action` — `src/main/java/klodovka/klaifmvp/autobuy/AutoBuyScreen.java`
- [x] `AutoBuyScreen` — `src/main/java/klodovka/klaifmvp/autobuy/AutoBuyScreen.java`
- [x] `ItemDraw` — `src/main/java/klodovka/klaifmvp/autobuy/AutoBuyScreen.java`
- [x] `FunTimeSphere` — `src/main/java/klodovka/klaifmvp/autobuy/SpecialAuctionItems.java`
- [x] `FunTimeTalisman` — `src/main/java/klodovka/klaifmvp/autobuy/SpecialAuctionItems.java`
- [x] `SpecialAuctionItems` — `src/main/java/klodovka/klaifmvp/autobuy/SpecialAuctionItems.java`
- [x] `AutoBuyController` — `src/main/java/klodovka/klaifmvp/autobuy/AutoBuyController.java`
- [x] `Target` — `src/main/java/klodovka/klaifmvp/autobuy/AutoBuyController.java`
- [x] `AuctionPriceScanner` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionPriceScanner.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionPriceScanner.java`
- [x] `AuctionText` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionText.java`
- [x] `AuctionListingParser` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionListingParser.java`
- [x] `AuctionItemCatalog` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionItemCatalog.java`
- [x] `AuctionItemRule` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionItemRule.java`
- [x] `AutoBuyConfig` — `src/main/java/klodovka/klaifmvp/autobuy/AutoBuyConfig.java`
- [x] `AuctionItemIcons` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionItemIcons.java`
- [x] `AuctionSort` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionSort.java`
- [x] `ModeLine` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionSort.java`
- [x] `AuctionCandidateIndex` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionCandidateIndex.java`
- [x] `AuctionMessageFilter` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionMessageFilter.java`
- [x] `AuctionListingCollector` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionListingCollector.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionListingCollector.java`
- [x] `AuctionSeller` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionSeller.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionSeller.java`
- [x] `AuctionListing` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionListing.java`
- [x] `BalancePoller` — `src/main/java/klodovka/klaifmvp/autobuy/BalancePoller.java`
- [x] `AuctionItemMarker` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionItemMarker.java`
- [x] `Type` — `src/main/java/klodovka/klaifmvp/autobuy/AuctionItemMarker.java`
- [x] `PurchaseHistoryEntry` — `src/main/java/klodovka/klaifmvp/autobuy/PurchaseHistoryEntry.java`

## Batch 8 — `klodovka.klaifmvp.automation` (30 classes)

- [x] `ServerAmounts` — `src/main/java/klodovka/klaifmvp/automation/ServerAmounts.java`
- [x] `CrafterAction` — `src/main/java/klodovka/klaifmvp/automation/TradeActions.java`
- [x] `TradeAction` — `src/main/java/klodovka/klaifmvp/automation/TradeActions.java`
- [x] `TradeActions` — `src/main/java/klodovka/klaifmvp/automation/TradeActions.java`
- [x] `ServerCommands` — `src/main/java/klodovka/klaifmvp/automation/ServerCommands.java`
- [x] `WorkstationSearch` — `src/main/java/klodovka/klaifmvp/automation/WorkstationSearch.java`
- [x] `AuctionLore` — `src/main/java/klodovka/klaifmvp/automation/AuctionLore.java`
- [x] `SafeCommand` — `src/main/java/klodovka/klaifmvp/automation/SafeCommand.java`
- [x] `CraftingGrid` — `src/main/java/klodovka/klaifmvp/automation/CraftingGrid.java`
- [x] `Recipe` — `src/main/java/klodovka/klaifmvp/automation/CraftingGrid.java`
- [x] `Result` — `src/main/java/klodovka/klaifmvp/automation/CraftingGrid.java`
- [x] `TickRateLimiter` — `src/main/java/klodovka/klaifmvp/automation/TickRateLimiter.java`
- [x] `RoleFinder` — `src/main/java/klodovka/klaifmvp/automation/RoleFinder.java`
- [x] `ServerIdentity` — `src/main/java/klodovka/klaifmvp/automation/ServerIdentity.java`
- [x] `AuctionPricing` — `src/main/java/klodovka/klaifmvp/automation/AuctionPricing.java`
- [x] `BrewingRecipe` — `src/main/java/klodovka/klaifmvp/automation/BrewingRecipe.java`
- [x] `ContainerActions` — `src/main/java/klodovka/klaifmvp/automation/ContainerActions.java`
- [x] `Supply` — `src/main/java/klodovka/klaifmvp/automation/BrewingRecipe.java`
- [x] `AnimalFeedProgress` — `src/main/java/klodovka/klaifmvp/automation/AnimalFeedProgress.java`
- [x] `CraftingDelivery` — `src/main/java/klodovka/klaifmvp/automation/CraftingDelivery.java`
- [x] `Progress` — `src/main/java/klodovka/klaifmvp/automation/AnimalFeedProgress.java`
- [x] `BlockPositionParser` — `src/main/java/klodovka/klaifmvp/automation/BlockPositionParser.java`
- [x] `HotbarItems` — `src/main/java/klodovka/klaifmvp/automation/HotbarItems.java`
- [x] `Action` — `src/main/java/klodovka/klaifmvp/automation/BrewingActions.java`
- [x] `AutomationModule` — `src/main/java/klodovka/klaifmvp/automation/AutomationModule.java`
- [x] `BrewingActions` — `src/main/java/klodovka/klaifmvp/automation/BrewingActions.java`
- [x] `NavigationTask` — `src/main/java/klodovka/klaifmvp/automation/NavigationTask.java`
- [x] `ActionTickTimer` — `src/main/java/klodovka/klaifmvp/automation/ActionTickTimer.java`
- [x] `CombatTagTracker` — `src/main/java/klodovka/klaifmvp/automation/CombatTagTracker.java`
- [x] `DepositLedger` — `src/main/java/klodovka/klaifmvp/automation/DepositLedger.java`

## Batch 9 — `klodovka.klaifmvp.automation` (10 classes)

- [x] `Entry` — `src/main/java/klodovka/klaifmvp/automation/DepositLedger.java`
- [x] `StateMachine` — `src/main/java/klodovka/klaifmvp/automation/StateMachine.java`
- [x] `AutomationCoordinator` — `src/main/java/klodovka/klaifmvp/automation/AutomationCoordinator.java`
- [x] `Claim` — `src/main/java/klodovka/klaifmvp/automation/AutomationCoordinator.java`
- [x] `RevocationReason` — `src/main/java/klodovka/klaifmvp/automation/AutomationCoordinator.java`
- [x] `ScoreboardBalance` — `src/main/java/klodovka/klaifmvp/automation/ScoreboardBalance.java`
- [x] `AutomationOwner` — `src/main/java/klodovka/klaifmvp/automation/AutomationOwner.java`
- [x] `AutomationPriority` — `src/main/java/klodovka/klaifmvp/automation/AutomationPriority.java`
- [x] `AutomationResource` — `src/main/java/klodovka/klaifmvp/automation/AutomationResource.java`
- [x] `ServerChatText` — `src/main/java/klodovka/klaifmvp/automation/ServerChatText.java`

## Batch 10 — `klodovka.klaifmvp.automation.auth` (5 classes)

- [x] `EncryptedCredential` — `src/main/java/klodovka/klaifmvp/automation/auth/ServerCredentialStore.java`
- [x] `Scope` — `src/main/java/klodovka/klaifmvp/automation/auth/ServerCredentialStore.java`
- [x] `ServerCredentialStore` — `src/main/java/klodovka/klaifmvp/automation/auth/ServerCredentialStore.java`
- [x] `Prompt` — `src/main/java/klodovka/klaifmvp/automation/auth/ServerAuthPrompt.java`
- [x] `ServerAuthPrompt` — `src/main/java/klodovka/klaifmvp/automation/auth/ServerAuthPrompt.java`

## Batch 11 — `klodovka.klaifmvp.automation.food` (6 classes)

- [x] `Candidate` — `src/main/java/klodovka/klaifmvp/automation/food/FoodSelection.java`
- [x] `FoodSelection` — `src/main/java/klodovka/klaifmvp/automation/food/FoodSelection.java`
- [x] `Kind` — `src/main/java/klodovka/klaifmvp/automation/food/FoodSelection.java`
- [x] `Location` — `src/main/java/klodovka/klaifmvp/automation/food/FoodSelection.java`
- [x] `FoodProfiles` — `src/main/java/klodovka/klaifmvp/automation/food/FoodProfiles.java`
- [x] `Profile` — `src/main/java/klodovka/klaifmvp/automation/food/FoodProfiles.java`

## Batch 12 — `klodovka.klaifmvp.automation.loot` (25 classes)

- [x] `LootServerText` — `src/main/java/klodovka/klaifmvp/automation/loot/LootServerText.java`
- [x] `TimerReading` — `src/main/java/klodovka/klaifmvp/automation/loot/LootServerText.java`
- [x] `ChestObservation` — `src/main/java/klodovka/klaifmvp/automation/loot/LootWorldScanner.java`
- [x] `LootWorldScanner` — `src/main/java/klodovka/klaifmvp/automation/loot/LootWorldScanner.java`
- [x] `MutableChest` — `src/main/java/klodovka/klaifmvp/automation/loot/LootWorldScanner.java`
- [x] `StorageChest` — `src/main/java/klodovka/klaifmvp/automation/loot/LootWorldScanner.java`
- [x] `StorageKind` — `src/main/java/klodovka/klaifmvp/automation/loot/LootWorldScanner.java`
- [x] `LootTargetScheduler` — `src/main/java/klodovka/klaifmvp/automation/loot/LootTargetScheduler.java`
- [x] `MutableMetrics` — `src/main/java/klodovka/klaifmvp/automation/loot/LootTargetScheduler.java`
- [x] `Snapshot` — `src/main/java/klodovka/klaifmvp/automation/loot/LootTargetScheduler.java`
- [x] `LootStateMachine` — `src/main/java/klodovka/klaifmvp/automation/loot/LootStateMachine.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/automation/loot/LootStateMachine.java`
- [x] `LootInventory` — `src/main/java/klodovka/klaifmvp/automation/loot/LootInventory.java`
- [x] `Credentials` — `src/main/java/klodovka/klaifmvp/automation/loot/LootTelegramLink.java`
- [x] `LinkStatus` — `src/main/java/klodovka/klaifmvp/automation/loot/LootTelegramLink.java`
- [x] `LootTelegramLink` — `src/main/java/klodovka/klaifmvp/automation/loot/LootTelegramLink.java`
- [x] `ChestApproach` — `src/main/java/klodovka/klaifmvp/automation/loot/ChestApproach.java`
- [x] `LootSessionStats` — `src/main/java/klodovka/klaifmvp/automation/loot/LootSessionStats.java`
- [x] `Snapshot` — `src/main/java/klodovka/klaifmvp/automation/loot/LootSessionStats.java`
- [x] `LootFilter` — `src/main/java/klodovka/klaifmvp/automation/loot/LootFilter.java`
- [x] `ChestLoadState` — `src/main/java/klodovka/klaifmvp/automation/loot/ChestLoadState.java`
- [x] `Transfer` — `src/main/java/klodovka/klaifmvp/automation/loot/ChestLoadState.java`
- [x] `WardenAggression` — `src/main/java/klodovka/klaifmvp/automation/loot/WardenAggression.java`
- [x] `LootServerActions` — `src/main/java/klodovka/klaifmvp/automation/loot/LootServerActions.java`
- [x] `ChestOpenGate` — `src/main/java/klodovka/klaifmvp/automation/loot/ChestOpenGate.java`

## Batch 13 — `klodovka.klaifmvp.automation.mining` (30 classes)

- [x] `Exclusion` — `src/main/java/klodovka/klaifmvp/automation/mining/TunnelPlanner.java`
- [x] `TunnelPlanner` — `src/main/java/klodovka/klaifmvp/automation/mining/TunnelPlanner.java`
- [x] `Contents` — `src/main/java/klodovka/klaifmvp/automation/mining/HalloweenAutomation.java`
- [x] `HalloweenAutomation` — `src/main/java/klodovka/klaifmvp/automation/mining/HalloweenAutomation.java`
- [x] `MineTimer` — `src/main/java/klodovka/klaifmvp/automation/mining/MineTimer.java`
- [x] `FunTimeMiningAdapter` — `src/main/java/klodovka/klaifmvp/automation/mining/MineServerAdapters.java`
- [x] `GenericMiningAdapter` — `src/main/java/klodovka/klaifmvp/automation/mining/MineServerAdapters.java`
- [x] `MineServerAdapters` — `src/main/java/klodovka/klaifmvp/automation/mining/MineServerAdapters.java`
- [x] `MiningInventory` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningInventory.java`
- [x] `BlockScan` — `src/main/java/klodovka/klaifmvp/automation/mining/BlockScan.java`
- [x] `Result` — `src/main/java/klodovka/klaifmvp/automation/mining/BlockScan.java`
- [x] `GridPoint` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningConfiguration.java`
- [x] `MiningConfiguration` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningConfiguration.java`
- [x] `Region` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningConfiguration.java`
- [x] `AnarchyMenuPage` — `src/main/java/klodovka/klaifmvp/automation/mining/AnarchyMenuPage.java`
- [x] `MineProfiles` — `src/main/java/klodovka/klaifmvp/automation/mining/MineProfiles.java`
- [x] `Profile` — `src/main/java/klodovka/klaifmvp/automation/mining/MineProfiles.java`
- [x] `MiningTransitions` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningTransitions.java`
- [x] `Signal` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningTransitions.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningTransitions.java`
- [x] `HalloweenProgress` — `src/main/java/klodovka/klaifmvp/automation/mining/HalloweenProgress.java`
- [x] `TunnelSafety` — `src/main/java/klodovka/klaifmvp/automation/mining/TunnelSafety.java`
- [x] `BulldozerLevel` — `src/main/java/klodovka/klaifmvp/automation/mining/BulldozerLevel.java`
- [x] `DungeonChestDetector` — `src/main/java/klodovka/klaifmvp/automation/mining/DungeonChestDetector.java`
- [x] `Candidate` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningTargetRank.java`
- [x] `DiggingMode` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningTargetRank.java`
- [x] `MiningTargetRank` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningTargetRank.java`
- [x] `MiningCandidates` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningCandidates.java`
- [x] `MineServerAdapter` — `src/main/java/klodovka/klaifmvp/automation/mining/MineServerAdapter.java`
- [x] `MiningResume` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningResume.java`

## Batch 14 — `klodovka.klaifmvp.automation.mining` (4 classes)

- [x] `Signal` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningResume.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/automation/mining/MiningResume.java`
- [x] `HalloweenTargets` — `src/main/java/klodovka/klaifmvp/automation/mining/HalloweenTargets.java`
- [x] `SavedViewRotation` — `src/main/java/klodovka/klaifmvp/automation/mining/SavedViewRotation.java`

## Batch 15 — `klodovka.klaifmvp.automation.navigation` (5 classes)

- [x] `BaritoneNavigator` — `src/main/java/klodovka/klaifmvp/automation/navigation/BaritoneNavigator.java`
- [x] `NavigationService` — `src/main/java/klodovka/klaifmvp/automation/navigation/NavigationService.java`
- [x] `Navigator` — `src/main/java/klodovka/klaifmvp/automation/navigation/Navigator.java`
- [x] `BaritoneOverlay` — `src/main/java/klodovka/klaifmvp/automation/navigation/BaritoneOverlay.java`
- [x] `NavigationPolicy` — `src/main/java/klodovka/klaifmvp/automation/navigation/NavigationPolicy.java`

## Batch 16 — `klodovka.klaifmvp.automation.peer` (11 classes)

- [x] `Envelope` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerProtocol.java`
- [x] `MoneyRequest` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerProtocol.java`
- [x] `Payload` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerProtocol.java`
- [x] `PeerProtocol` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerProtocol.java`
- [x] `Status` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerProtocol.java`
- [x] `Type` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerProtocol.java`
- [x] `PeerReplayJournal` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerReplayJournal.java`
- [x] `Peer` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerTransport.java`
- [x] `PeerTransport` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerTransport.java`
- [x] `ReplayKey` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerTransport.java`
- [x] `PeerToken` — `src/main/java/klodovka/klaifmvp/automation/peer/PeerToken.java`

## Batch 17 — `klodovka.klaifmvp.autosell` (5 classes)

- [x] `AutoSellInventoryScreen` — `src/main/java/klodovka/klaifmvp/autosell/AutoSellInventoryScreen.java`
- [x] `Result` — `src/main/java/klodovka/klaifmvp/autosell/SellMenuActions.java`
- [x] `SellMenuActions` — `src/main/java/klodovka/klaifmvp/autosell/SellMenuActions.java`
- [x] `AutoSellMovementGuard` — `src/main/java/klodovka/klaifmvp/autosell/AutoSellMovementGuard.java`
- [x] `SellMenuTitles` — `src/main/java/klodovka/klaifmvp/autosell/SellMenuTitles.java`

## Batch 18 — `klodovka.klaifmvp.bootstrap` (1 classes)

- [x] `DaamkyPreLaunch` — `src/main/java/klodovka/klaifmvp/bootstrap/DaamkyPreLaunch.java`

## Batch 19 — `klodovka.klaifmvp.bot` (6 classes)

- [x] `BotManager` — `src/main/java/klodovka/klaifmvp/bot/BotManager.java`
- [x] `Snapshot` — `src/main/java/klodovka/klaifmvp/bot/BotManager.java`
- [x] `BotSession` — `src/main/java/klodovka/klaifmvp/bot/BotSession.java`
- [x] `Incoming` — `src/main/java/klodovka/klaifmvp/bot/BotSession.java`
- [x] `BotConnection` — `src/main/java/klodovka/klaifmvp/bot/BotConnection.java`
- [x] `BotHandshake` — `src/main/java/klodovka/klaifmvp/bot/BotHandshake.java`

## Batch 20 — `klodovka.klaifmvp.chat` (17 classes)

- [x] `NameProtection` — `src/main/java/klodovka/klaifmvp/chat/NameProtection.java`
- [x] `Part` — `src/main/java/klodovka/klaifmvp/chat/NameProtection.java`
- [x] `PartsBuilder` — `src/main/java/klodovka/klaifmvp/chat/NameProtection.java`
- [x] `ProtectionCache` — `src/main/java/klodovka/klaifmvp/chat/NameProtection.java`
- [x] `Replacement` — `src/main/java/klodovka/klaifmvp/chat/NameProtection.java`
- [x] `Rules` — `src/main/java/klodovka/klaifmvp/chat/NameProtection.java`
- [x] `RulesCache` — `src/main/java/klodovka/klaifmvp/chat/NameProtection.java`
- [x] `ChatMessages` — `src/main/java/klodovka/klaifmvp/chat/ChatMessages.java`
- [x] `ChatNameDecorator` — `src/main/java/klodovka/klaifmvp/chat/ChatNameDecorator.java`
- [x] `Sender` — `src/main/java/klodovka/klaifmvp/chat/ChatNameDecorator.java`
- [x] `SensitiveCommandMask` — `src/main/java/klodovka/klaifmvp/chat/SensitiveCommandMask.java`
- [x] `ChatTextFormatting` — `src/main/java/klodovka/klaifmvp/chat/ChatTextFormatting.java`
- [x] `LocalCommandClick` — `src/main/java/klodovka/klaifmvp/chat/LocalCommandClick.java`
- [x] `TaggedChatMessages` — `src/main/java/klodovka/klaifmvp/chat/TaggedChatMessages.java`
- [x] `ChatMessageDeduplicator` — `src/main/java/klodovka/klaifmvp/chat/ChatMessageDeduplicator.java`
- [x] `Key` — `src/main/java/klodovka/klaifmvp/chat/ChatMessageDeduplicator.java`
- [x] `ChatSenderCache` — `src/main/java/klodovka/klaifmvp/chat/ChatSenderCache.java`

## Batch 21 — `klodovka.klaifmvp.combat` (30 classes)

- [x] `MovementPredictor` — `src/main/java/klodovka/klaifmvp/combat/MovementPredictor.java`
- [x] `SimulatedPlayerInput` — `src/main/java/klodovka/klaifmvp/combat/MovementPredictor.java`
- [x] `AimSearchResult` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `DamageExposureKey` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `ExplosionDamage` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `ExposureKey` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `ExposureSamplesKey` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `FaceSearchResult` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `ObsidianObstructionKey` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `PlacementFace` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `PlacementFaceKey` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `SelfBoxesKey` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `SupportAimKey` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `VisibilityKey` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `VisibilityResult` — `src/main/java/klodovka/klaifmvp/combat/ExplosionDamage.java`
- [x] `RotationTelemetry` — `src/main/java/klodovka/klaifmvp/combat/RotationTelemetry.java`
- [x] `MatrixPlacement` — `src/main/java/klodovka/klaifmvp/combat/PlacementRotations.java`
- [x] `PlacementKey` — `src/main/java/klodovka/klaifmvp/combat/PlacementRotations.java`
- [x] `PlacementRotations` — `src/main/java/klodovka/klaifmvp/combat/PlacementRotations.java`
- [x] `ClickTarget` — `src/main/java/klodovka/klaifmvp/combat/CombatInteractions.java`
- [x] `CombatInteractions` — `src/main/java/klodovka/klaifmvp/combat/CombatInteractions.java`
- [x] `ActionType` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `BestCandidate` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `Candidate` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `CellOccupancy` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `CrystalActionPlanner` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `DetonationCandidatesKey` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `DigCandidate` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `DigPlan` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `FloodState` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`

## Batch 22 — `klodovka.klaifmvp.combat` (30 classes)

- [x] `ItemClearanceKey` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `ItemClearanceSearch` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `NonItemOccupancyKey` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `OccupancyKey` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `PlacementCandidatesKey` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `PlacementSearch` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `SolverContext` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `SolverParams` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `TargetPlan` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `Verdict` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionPlanner.java`
- [x] `ProjectileSolver` — `src/main/java/klodovka/klaifmvp/combat/ProjectileSolver.java`
- [x] `Solution` — `src/main/java/klodovka/klaifmvp/combat/ProjectileSolver.java`
- [x] `BlockRaycastCache` — `src/main/java/klodovka/klaifmvp/combat/BlockRaycastCache.java`
- [x] `Motion` — `src/main/java/klodovka/klaifmvp/combat/TargetMotion.java`
- [x] `TargetMotion` — `src/main/java/klodovka/klaifmvp/combat/TargetMotion.java`
- [x] `TargetRaycast` — `src/main/java/klodovka/klaifmvp/combat/TargetRaycast.java`
- [x] `CriticalAttackTiming` — `src/main/java/klodovka/klaifmvp/combat/CriticalAttackTiming.java`
- [x] `MiningController` — `src/main/java/klodovka/klaifmvp/combat/MiningController.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/combat/MiningController.java`
- [x] `DuelSequence` — `src/main/java/klodovka/klaifmvp/combat/DuelSequence.java`
- [x] `Kit` — `src/main/java/klodovka/klaifmvp/combat/DuelSequence.java`
- [x] `MenuKind` — `src/main/java/klodovka/klaifmvp/combat/DuelSequence.java`
- [x] `AuraAimOptions` — `src/main/java/klodovka/klaifmvp/combat/AuraAimOptions.java`
- [x] `DamageLimits` — `src/main/java/klodovka/klaifmvp/combat/DamageLimits.java`
- [x] `AttackKnockback` — `src/main/java/klodovka/klaifmvp/combat/AttackKnockback.java`
- [x] `CombatItemUse` — `src/main/java/klodovka/klaifmvp/combat/CombatItemUse.java`
- [x] `MaceSmash` — `src/main/java/klodovka/klaifmvp/combat/MaceSmash.java`
- [x] `ServerTickClock` — `src/main/java/klodovka/klaifmvp/combat/ServerTickClock.java`
- [x] `CrystalActionOverlay` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionOverlay.java`
- [x] `Flash` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionOverlay.java`

## Batch 23 — `klodovka.klaifmvp.combat` (30 classes)

- [x] `TargetScoring` — `src/main/java/klodovka/klaifmvp/combat/TargetScoring.java`
- [x] `Type` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionOverlay.java`
- [x] `MovementPacketBatch` — `src/main/java/klodovka/klaifmvp/combat/MovementPacketBatch.java`
- [x] `ServerAttackRules` — `src/main/java/klodovka/klaifmvp/combat/ServerAttackRules.java`
- [x] `AttackPreparation` — `src/main/java/klodovka/klaifmvp/combat/AttackPreparation.java`
- [x] `BlockReservations` — `src/main/java/klodovka/klaifmvp/combat/BlockReservations.java`
- [x] `AttackCooldown` — `src/main/java/klodovka/klaifmvp/combat/AttackCooldown.java`
- [x] `MaceEquipState` — `src/main/java/klodovka/klaifmvp/combat/MaceEquipState.java`
- [x] `PredictedBlockCandidates` — `src/main/java/klodovka/klaifmvp/combat/PredictedBlockCandidates.java`
- [x] `ShieldCombat` — `src/main/java/klodovka/klaifmvp/combat/ShieldCombat.java`
- [x] `BowDrawTimer` — `src/main/java/klodovka/klaifmvp/combat/BowDrawTimer.java`
- [x] `Action` — `src/main/java/klodovka/klaifmvp/combat/ExplosionActionState.java`
- [x] `ExplosionActionState` — `src/main/java/klodovka/klaifmvp/combat/ExplosionActionState.java`
- [x] `TargetHitRadius` — `src/main/java/klodovka/klaifmvp/combat/TargetHitRadius.java`
- [x] `AttackPacketReceipt` — `src/main/java/klodovka/klaifmvp/combat/AttackPacketReceipt.java`
- [x] `MovementHistory` — `src/main/java/klodovka/klaifmvp/combat/MovementHistory.java`
- [x] `Snapshot` — `src/main/java/klodovka/klaifmvp/combat/MovementHistory.java`
- [x] `WindChargeLift` — `src/main/java/klodovka/klaifmvp/combat/WindChargeLift.java`
- [x] `FlightDetector` — `src/main/java/klodovka/klaifmvp/combat/FlightDetector.java`
- [x] `PlanningCache` — `src/main/java/klodovka/klaifmvp/combat/PlanningCache.java`
- [x] `ExplosionCandidates` — `src/main/java/klodovka/klaifmvp/combat/ExplosionCandidates.java`
- [x] `Attack` — `src/main/java/klodovka/klaifmvp/combat/AttackReceipts.java`
- [x] `AttackReceipts` — `src/main/java/klodovka/klaifmvp/combat/AttackReceipts.java`
- [x] `CombatAimGeometry` — `src/main/java/klodovka/klaifmvp/combat/CombatAimGeometry.java`
- [x] `PendingCrystalAttacks` — `src/main/java/klodovka/klaifmvp/combat/PendingCrystalAttacks.java`
- [x] `Choice` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionRanking.java`
- [x] `CrystalActionRanking` — `src/main/java/klodovka/klaifmvp/combat/CrystalActionRanking.java`
- [x] `PendingPlacements` — `src/main/java/klodovka/klaifmvp/combat/PendingPlacements.java`
- [x] `SprintReset` — `src/main/java/klodovka/klaifmvp/combat/SprintReset.java`
- [x] `EntityKey` — `src/main/java/klodovka/klaifmvp/combat/TargetTimers.java`

## Batch 24 — `klodovka.klaifmvp.combat` (25 classes)

- [x] `ExplosionPriority` — `src/main/java/klodovka/klaifmvp/combat/ExplosionPriority.java`
- [x] `TargetTimers` — `src/main/java/klodovka/klaifmvp/combat/TargetTimers.java`
- [x] `CrystalOpenWindow` — `src/main/java/klodovka/klaifmvp/combat/CrystalOpenWindow.java`
- [x] `CrystalPlacement` — `src/main/java/klodovka/klaifmvp/combat/CrystalPlacement.java`
- [x] `ExplosionPacing` — `src/main/java/klodovka/klaifmvp/combat/ExplosionPacing.java`
- [x] `PlacementDelay` — `src/main/java/klodovka/klaifmvp/combat/PlacementDelay.java`
- [x] `PlayerAimPosition` — `src/main/java/klodovka/klaifmvp/combat/PlayerAimPosition.java`
- [x] `FailedPlacementCache` — `src/main/java/klodovka/klaifmvp/combat/FailedPlacementCache.java`
- [x] `Failure` — `src/main/java/klodovka/klaifmvp/combat/FailedPlacementCache.java`
- [x] `AttackBudget` — `src/main/java/klodovka/klaifmvp/combat/AttackBudget.java`
- [x] `AxeFollowUp` — `src/main/java/klodovka/klaifmvp/combat/AxeFollowUp.java`
- [x] `DeferredCombatWork` — `src/main/java/klodovka/klaifmvp/combat/DeferredCombatWork.java`
- [x] `OccupiedBlocks` — `src/main/java/klodovka/klaifmvp/combat/OccupiedBlocks.java`
- [x] `Box` — `src/main/java/klodovka/klaifmvp/combat/CombatGizmos.java`
- [x] `CombatGizmos` — `src/main/java/klodovka/klaifmvp/combat/CombatGizmos.java`
- [x] `AttackInputFreeze` — `src/main/java/klodovka/klaifmvp/combat/AttackInputFreeze.java`
- [x] `AttackRange` — `src/main/java/klodovka/klaifmvp/combat/AttackRange.java`
- [x] `CurrentCombatTarget` — `src/main/java/klodovka/klaifmvp/combat/CurrentCombatTarget.java`
- [x] `InteractionBudget` — `src/main/java/klodovka/klaifmvp/combat/InteractionBudget.java`
- [x] `SentSprintState` — `src/main/java/klodovka/klaifmvp/combat/SentSprintState.java`
- [x] `TargetFilterBuilder` — `src/main/java/klodovka/klaifmvp/combat/TargetSelectionOptions.java`
- [x] `TargetGroups` — `src/main/java/klodovka/klaifmvp/combat/TargetGroups.java`
- [x] `TargetPositionHistory` — `src/main/java/klodovka/klaifmvp/combat/TargetPositionHistory.java`
- [x] `TargetSelectionOptions` — `src/main/java/klodovka/klaifmvp/combat/TargetSelectionOptions.java`
- [x] `WeaponAttack` — `src/main/java/klodovka/klaifmvp/combat/WeaponAttack.java`

## Batch 25 — `klodovka.klaifmvp.combat.elytra` (13 classes)

- [x] `ElytraPrediction` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraPrediction.java`
- [x] `Boost` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraInterceptPlanner.java`
- [x] `BoostModel` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraInterceptPlanner.java`
- [x] `ElytraInterceptPlanner` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraInterceptPlanner.java`
- [x] `Flight` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraInterceptPlanner.java`
- [x] `Motion` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraInterceptPlanner.java`
- [x] `MotionTracker` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraInterceptPlanner.java`
- [x] `Plan` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraInterceptPlanner.java`
- [x] `PredictiveElytraTargeting` — `src/main/java/klodovka/klaifmvp/combat/elytra/PredictiveElytraTargeting.java`
- [x] `TargetIntercept` — `src/main/java/klodovka/klaifmvp/combat/elytra/TargetIntercept.java`
- [x] `SmartElytraTargeting` — `src/main/java/klodovka/klaifmvp/combat/elytra/SmartElytraTargeting.java`
- [x] `BoxGizmo` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraPursuit.java`
- [x] `ElytraPursuit` — `src/main/java/klodovka/klaifmvp/combat/elytra/ElytraPursuit.java`

## Batch 26 — `klodovka.klaifmvp.command` (6 classes)

- [x] `CommandManager` — `src/main/java/klodovka/klaifmvp/command/CommandManager.java`
- [x] `CommandActions` — `src/main/java/klodovka/klaifmvp/command/CommandActions.java`
- [x] `CommandConfigStore` — `src/main/java/klodovka/klaifmvp/command/CommandConfigStore.java`
- [x] `Command` — `src/main/java/klodovka/klaifmvp/command/Command.java`
- [x] `Macro` — `src/main/java/klodovka/klaifmvp/command/Macro.java`
- [x] `TrollTextFile` — `src/main/java/klodovka/klaifmvp/command/TrollTextFile.java`

## Batch 27 — `klodovka.klaifmvp.command.impl` (28 classes)

- [x] `SearchCommand` — `src/main/java/klodovka/klaifmvp/command/impl/SearchCommand.java`
- [x] `Waypoint` — `src/main/java/klodovka/klaifmvp/command/impl/WaypointCommand.java`
- [x] `WaypointCommand` — `src/main/java/klodovka/klaifmvp/command/impl/WaypointCommand.java`
- [x] `GpsCommand` — `src/main/java/klodovka/klaifmvp/command/impl/GpsCommand.java`
- [x] `TrollCommand` — `src/main/java/klodovka/klaifmvp/command/impl/TrollCommand.java`
- [x] `TeleportCommand` — `src/main/java/klodovka/klaifmvp/command/impl/TeleportCommand.java`
- [x] `NeuroCommand` — `src/main/java/klodovka/klaifmvp/command/impl/NeuroCommand.java`
- [x] `BlockEspCommand` — `src/main/java/klodovka/klaifmvp/command/impl/BlockEspCommand.java`
- [x] `ReportCommand` — `src/main/java/klodovka/klaifmvp/command/impl/ReportCommand.java`
- [x] `ReconnectCommand` — `src/main/java/klodovka/klaifmvp/command/impl/ReconnectCommand.java`
- [x] `Step` — `src/main/java/klodovka/klaifmvp/command/impl/ReconnectCommand.java`
- [x] `Target` — `src/main/java/klodovka/klaifmvp/command/impl/ReconnectCommand.java`
- [x] `BracketType` — `src/main/java/klodovka/klaifmvp/command/impl/HelpCommand.java`
- [x] `CommandInfo` — `src/main/java/klodovka/klaifmvp/command/impl/HelpCommand.java`
- [x] `FriendCommand` — `src/main/java/klodovka/klaifmvp/command/impl/FriendCommand.java`
- [x] `HelpCommand` — `src/main/java/klodovka/klaifmvp/command/impl/HelpCommand.java`
- [x] `ConfigCommand` — `src/main/java/klodovka/klaifmvp/command/impl/ConfigCommand.java`
- [x] `StreamerModeCommand` — `src/main/java/klodovka/klaifmvp/command/impl/StreamerModeCommand.java`
- [x] `BindCommand` — `src/main/java/klodovka/klaifmvp/command/impl/BindCommand.java`
- [x] `InvseeCommand` — `src/main/java/klodovka/klaifmvp/command/impl/InvseeCommand.java`
- [x] `IrcCommand` — `src/main/java/klodovka/klaifmvp/command/impl/IrcCommand.java`
- [x] `MacroCommand` — `src/main/java/klodovka/klaifmvp/command/impl/MacroCommand.java`
- [x] `PartyCommand` — `src/main/java/klodovka/klaifmvp/command/impl/PartyCommand.java`
- [x] `BotCommand` — `src/main/java/klodovka/klaifmvp/command/impl/BotCommand.java`
- [x] `FakePlayerCommand` — `src/main/java/klodovka/klaifmvp/command/impl/FakePlayerCommand.java`
- [x] `NbtParserCommand` — `src/main/java/klodovka/klaifmvp/command/impl/NbtParserCommand.java`
- [x] `PrefixCommand` — `src/main/java/klodovka/klaifmvp/command/impl/PrefixCommand.java`
- [x] `StaffDebugCommand` — `src/main/java/klodovka/klaifmvp/command/impl/StaffDebugCommand.java`

## Batch 28 — `klodovka.klaifmvp.config` (9 classes)

- [x] `ServerOptionMigration` — `src/main/java/klodovka/klaifmvp/config/ServerOptionMigration.java`
- [x] `ModuleConfigStore` — `src/main/java/klodovka/klaifmvp/config/ModuleConfigStore.java`
- [x] `MenuConfig` — `src/main/java/klodovka/klaifmvp/config/MenuConfig.java`
- [x] `BlockEspStore` — `src/main/java/klodovka/klaifmvp/config/BlockEspStore.java`
- [x] `Entry` — `src/main/java/klodovka/klaifmvp/config/BlockEspStore.java`
- [x] `NoPushConfigMigration` — `src/main/java/klodovka/klaifmvp/config/NoPushConfigMigration.java`
- [x] `AmbienceConfigMigration` — `src/main/java/klodovka/klaifmvp/config/AmbienceConfigMigration.java`
- [x] `HeadSwapConfigMigration` — `src/main/java/klodovka/klaifmvp/config/HeadSwapConfigMigration.java`
- [x] `ConfigFiles` — `src/main/java/klodovka/klaifmvp/config/ConfigFiles.java`

## Batch 29 — `klodovka.klaifmvp.config.cloud` (2 classes)

- [x] `CloudConfigClient` — `src/main/java/klodovka/klaifmvp/config/cloud/CloudConfigClient.java`
- [x] `CloudConfigCredential` — `src/main/java/klodovka/klaifmvp/config/cloud/CloudConfigCredential.java`

## Batch 30 — `klodovka.klaifmvp.cosmetic` (30 classes)

- [x] `Vertex` — `src/main/java/klodovka/klaifmvp/cosmetic/WingGeometry.java`
- [x] `WingGeometry` — `src/main/java/klodovka/klaifmvp/cosmetic/WingGeometry.java`
- [x] `AnimatedCosmeticModel` — `src/main/java/klodovka/klaifmvp/cosmetic/AnimatedCosmeticModel.java`
- [x] `Bone` — `src/main/java/klodovka/klaifmvp/cosmetic/AnimatedCosmeticModel.java`
- [x] `Clip` — `src/main/java/klodovka/klaifmvp/cosmetic/AnimatedCosmeticModel.java`
- [x] `Draw` — `src/main/java/klodovka/klaifmvp/cosmetic/AnimatedCosmeticModel.java`
- [x] `Key` — `src/main/java/klodovka/klaifmvp/cosmetic/AnimatedCosmeticModel.java`
- [x] `Quad` — `src/main/java/klodovka/klaifmvp/cosmetic/AnimatedCosmeticModel.java`
- [x] `Track` — `src/main/java/klodovka/klaifmvp/cosmetic/AnimatedCosmeticModel.java`
- [x] `Design` — `src/main/java/klodovka/klaifmvp/cosmetic/WingStructure.java`
- [x] `WingStructure` — `src/main/java/klodovka/klaifmvp/cosmetic/WingStructure.java`
- [x] `AnimalHatGeometry` — `src/main/java/klodovka/klaifmvp/cosmetic/AnimalHatGeometry.java`
- [x] `CrownGeometry` — `src/main/java/klodovka/klaifmvp/cosmetic/CrownGeometry.java`
- [x] `ImportedCosmeticLayer` — `src/main/java/klodovka/klaifmvp/cosmetic/ImportedCosmeticLayer.java`
- [x] `CosmeticSelection` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticSelection.java`
- [x] `CosmeticDraw` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticDraw.java`
- [x] `CosmeticSync` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticSync.java`
- [x] `WingModels` — `src/main/java/klodovka/klaifmvp/cosmetic/WingModels.java`
- [x] `ImportedCosmetics` — `src/main/java/klodovka/klaifmvp/cosmetic/ImportedCosmetics.java`
- [x] `Item` — `src/main/java/klodovka/klaifmvp/cosmetic/ImportedCosmetics.java`
- [x] `CosmeticShading` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticShading.java`
- [x] `CosmeticLabels` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticLabels.java`
- [x] `HatModels` — `src/main/java/klodovka/klaifmvp/cosmetic/HatModels.java`
- [x] `CosmeticBodyTransform` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticBodyTransform.java`
- [x] `CosmeticSubmit` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticSubmit.java`
- [x] `CosmeticSnapshot` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticSnapshot.java`
- [x] `CosmeticCredential` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticCredential.java`
- [x] `HatRenderLayer` — `src/main/java/klodovka/klaifmvp/cosmetic/HatRenderLayer.java`
- [x] `WingRenderLayer` — `src/main/java/klodovka/klaifmvp/cosmetic/WingRenderLayer.java`
- [x] `HatStyle` — `src/main/java/klodovka/klaifmvp/cosmetic/HatStyle.java`

## Batch 31 — `klodovka.klaifmvp.cosmetic` (8 classes)

- [x] `WingStyle` — `src/main/java/klodovka/klaifmvp/cosmetic/WingStyle.java`
- [x] `CosmeticCape` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticCape.java`
- [x] `CosmeticRenderTypes` — `src/main/java/klodovka/klaifmvp/cosmetic/CosmeticRenderTypes.java`
- [x] `Frame` — `src/main/java/klodovka/klaifmvp/cosmetic/HatFrames.java`
- [x] `Frame` — `src/main/java/klodovka/klaifmvp/cosmetic/WingFrames.java`
- [x] `HatFrames` — `src/main/java/klodovka/klaifmvp/cosmetic/HatFrames.java`
- [x] `IrisCosmeticMaterials` — `src/main/java/klodovka/klaifmvp/cosmetic/IrisCosmeticMaterials.java`
- [x] `WingFrames` — `src/main/java/klodovka/klaifmvp/cosmetic/WingFrames.java`

## Batch 32 — `klodovka.klaifmvp.dance` (23 classes)

- [x] `EmoteWheelScreen` — `src/main/java/klodovka/klaifmvp/dance/EmoteWheelScreen.java`
- [x] `BendingModelCube` — `src/main/java/klodovka/klaifmvp/dance/BendingModelCube.java`
- [x] `Face` — `src/main/java/klodovka/klaifmvp/dance/BendingModelCube.java`
- [x] `DanceClip` — `src/main/java/klodovka/klaifmvp/dance/DanceClip.java`
- [x] `Blend` — `src/main/java/klodovka/klaifmvp/dance/DanceController.java`
- [x] `DanceController` — `src/main/java/klodovka/klaifmvp/dance/DanceController.java`
- [x] `Frame` — `src/main/java/klodovka/klaifmvp/dance/DanceController.java`
- [x] `DanceFootSolver` — `src/main/java/klodovka/klaifmvp/dance/DanceFootSolver.java`
- [x] `DancePose` — `src/main/java/klodovka/klaifmvp/dance/DancePose.java`
- [x] `DanceDigitRenderer` — `src/main/java/klodovka/klaifmvp/dance/DanceDigitRenderer.java`
- [x] `Digit` — `src/main/java/klodovka/klaifmvp/dance/DanceDigitRenderer.java`
- [x] `DanceAudio` — `src/main/java/klodovka/klaifmvp/dance/DanceAudio.java`
- [x] `Track` — `src/main/java/klodovka/klaifmvp/dance/DanceAudio.java`
- [x] `SpeakingNameTag` — `src/main/java/klodovka/klaifmvp/dance/SpeakingNameTag.java`
- [x] `PhraseReceipts` — `src/main/java/klodovka/klaifmvp/dance/PhraseReceipts.java`
- [x] `DanceDigitLayer` — `src/main/java/klodovka/klaifmvp/dance/DanceDigitLayer.java`
- [x] `DanceStyle` — `src/main/java/klodovka/klaifmvp/dance/DanceStyle.java`
- [x] `Joint` — `src/main/java/klodovka/klaifmvp/dance/DanceStyle.java`
- [x] `Pose` — `src/main/java/klodovka/klaifmvp/dance/DanceStyle.java`
- [x] `Pending` — `src/main/java/klodovka/klaifmvp/dance/VoicePhrasePlayback.java`
- [x] `Voice` — `src/main/java/klodovka/klaifmvp/dance/VoicePhrasePlayback.java`
- [x] `VoicePhrasePlayback` — `src/main/java/klodovka/klaifmvp/dance/VoicePhrasePlayback.java`
- [x] `VoicePhrase` — `src/main/java/klodovka/klaifmvp/dance/VoicePhrase.java`

## Batch 33 — `klodovka.klaifmvp.diagnostic` (6 classes)

- [x] `CrashDiagnostics` — `src/main/java/klodovka/klaifmvp/diagnostic/CrashDiagnostics.java`
- [x] `CrashLogBuffer` — `src/main/java/klodovka/klaifmvp/diagnostic/CrashLogBuffer.java`
- [x] `ClientCrashSnapshot` — `src/main/java/klodovka/klaifmvp/diagnostic/ClientCrashSnapshot.java`
- [x] `CrashLogAppender` — `src/main/java/klodovka/klaifmvp/diagnostic/CrashLogAppender.java`
- [x] `CrashObserverScript` — `src/main/java/klodovka/klaifmvp/diagnostic/CrashObserverScript.java`
- [x] `CrashUploadQueue` — `src/main/java/klodovka/klaifmvp/diagnostic/CrashUploadQueue.java`

## Batch 34 — `klodovka.klaifmvp.discord` (12 classes)

- [x] `DiscordPresence` — `src/main/java/klodovka/klaifmvp/discord/DiscordPresence.java`
- [x] `DisconnectedCallback` — `src/main/java/klodovka/klaifmvp/discord/DiscordEventHandlers.java`
- [x] `DiscordEventHandlers` — `src/main/java/klodovka/klaifmvp/discord/DiscordEventHandlers.java`
- [x] `DiscordUser` — `src/main/java/klodovka/klaifmvp/discord/DiscordEventHandlers.java`
- [x] `ErroredCallback` — `src/main/java/klodovka/klaifmvp/discord/DiscordEventHandlers.java`
- [x] `JoinGameCallback` — `src/main/java/klodovka/klaifmvp/discord/DiscordEventHandlers.java`
- [x] `JoinRequestCallback` — `src/main/java/klodovka/klaifmvp/discord/DiscordEventHandlers.java`
- [x] `ReadyCallback` — `src/main/java/klodovka/klaifmvp/discord/DiscordEventHandlers.java`
- [x] `SpectateGameCallback` — `src/main/java/klodovka/klaifmvp/discord/DiscordEventHandlers.java`
- [x] `DiscordNativeLibrary` — `src/main/java/klodovka/klaifmvp/discord/DiscordNativeLibrary.java`
- [x] `DiscordRpcLibrary` — `src/main/java/klodovka/klaifmvp/discord/DiscordRpcLibrary.java`
- [x] `DiscordRichPresence` — `src/main/java/klodovka/klaifmvp/discord/DiscordRichPresence.java`

## Batch 35 — `klodovka.klaifmvp.event` (17 classes)

- [x] `EventBus` — `src/main/java/klodovka/klaifmvp/event/EventBus.java`
- [x] `EventRegistry` — `src/main/java/klodovka/klaifmvp/event/EventRegistry.java`
- [x] `EventInvoker` — `src/main/java/klodovka/klaifmvp/event/EventInvoker.java`
- [x] `CancellableEvent` — `src/main/java/klodovka/klaifmvp/event/CancellableEvent.java`
- [x] `Event` — `src/main/java/klodovka/klaifmvp/event/Event.java`
- [x] `EventInvocationException` — `src/main/java/klodovka/klaifmvp/event/EventInvokerFactory.java`
- [x] `EventInvokerFactory` — `src/main/java/klodovka/klaifmvp/event/EventInvokerFactory.java`
- [x] `EventListenerMetadata` — `src/main/java/klodovka/klaifmvp/event/EventListenerMetadata.java`
- [x] `EventPool` — `src/main/java/klodovka/klaifmvp/event/EventPool.java`
- [x] `ListenerDefinition` — `src/main/java/klodovka/klaifmvp/event/ListenerDefinition.java`
- [x] `ListenerRegistration` — `src/main/java/klodovka/klaifmvp/event/ListenerRegistration.java`
- [x] `ListenerSnapshot` — `src/main/java/klodovka/klaifmvp/event/ListenerSnapshot.java`
- [x] `ModuleStateChangedEvent` — `src/main/java/klodovka/klaifmvp/event/ModuleStateChangedEvent.java`
- [x] `PacketEventDispatcher` — `src/main/java/klodovka/klaifmvp/event/PacketEventDispatcher.java`
- [x] `Render3DEvent` — `src/main/java/klodovka/klaifmvp/event/Render3DEvent.java`
- [x] `Subscribe` — `src/main/java/klodovka/klaifmvp/event/Subscribe.java`
- [x] `TickContext` — `src/main/java/klodovka/klaifmvp/event/TickContext.java`

## Batch 36 — `klodovka.klaifmvp.event.client` (9 classes)

- [x] `AttackEvent` — `src/main/java/klodovka/klaifmvp/event/client/AttackEvent.java`
- [x] `ClientStartEvent` — `src/main/java/klodovka/klaifmvp/event/client/ClientStartEvent.java`
- [x] `DisconnectEvent` — `src/main/java/klodovka/klaifmvp/event/client/DisconnectEvent.java`
- [x] `GameTickEvent` — `src/main/java/klodovka/klaifmvp/event/client/GameTickEvent.java`
- [x] `ResourceReloadEvent` — `src/main/java/klodovka/klaifmvp/event/client/ResourceReloadEvent.java`
- [x] `ShutdownEvent` — `src/main/java/klodovka/klaifmvp/event/client/ShutdownEvent.java`
- [x] `UseItemEvent` — `src/main/java/klodovka/klaifmvp/event/client/UseItemEvent.java`
- [x] `WorldJoinEvent` — `src/main/java/klodovka/klaifmvp/event/client/WorldJoinEvent.java`
- [x] `WorldLeaveEvent` — `src/main/java/klodovka/klaifmvp/event/client/WorldLeaveEvent.java`

## Batch 37 — `klodovka.klaifmvp.event.input` (6 classes)

- [x] `KeyboardMovementEvent` — `src/main/java/klodovka/klaifmvp/event/input/KeyboardMovementEvent.java`
- [x] `CharacterInputEvent` — `src/main/java/klodovka/klaifmvp/event/input/CharacterInputEvent.java`
- [x] `KeyboardInputEvent` — `src/main/java/klodovka/klaifmvp/event/input/KeyboardInputEvent.java`
- [x] `KeyboardMovementPostEvent` — `src/main/java/klodovka/klaifmvp/event/input/KeyboardMovementPostEvent.java`
- [x] `MouseButtonInputEvent` — `src/main/java/klodovka/klaifmvp/event/input/MouseButtonInputEvent.java`
- [x] `MouseScrollEvent` — `src/main/java/klodovka/klaifmvp/event/input/MouseScrollEvent.java`

## Batch 38 — `klodovka.klaifmvp.event.network` (4 classes)

- [x] `PacketReceiveEvent` — `src/main/java/klodovka/klaifmvp/event/network/PacketReceiveEvent.java`
- [x] `PacketSendEvent` — `src/main/java/klodovka/klaifmvp/event/network/PacketSendEvent.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/event/network/PacketReceiveEvent.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/event/network/PacketSendEvent.java`

## Batch 39 — `klodovka.klaifmvp.event.player` (11 classes)

- [x] `BlockAttackEvent` — `src/main/java/klodovka/klaifmvp/event/player/BlockAttackEvent.java`
- [x] `EntityMoveEvent` — `src/main/java/klodovka/klaifmvp/event/player/EntityMoveEvent.java`
- [x] `FireworkBoostEvent` — `src/main/java/klodovka/klaifmvp/event/player/FireworkBoostEvent.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/event/player/PlayerTickEvent.java`
- [x] `PlayerJumpEvent` — `src/main/java/klodovka/klaifmvp/event/player/PlayerJumpEvent.java`
- [x] `PlayerMotionAppliedEvent` — `src/main/java/klodovka/klaifmvp/event/player/PlayerMotionAppliedEvent.java`
- [x] `PlayerMotionEvent` — `src/main/java/klodovka/klaifmvp/event/player/PlayerMotionEvent.java`
- [x] `PlayerPositionSentEvent` — `src/main/java/klodovka/klaifmvp/event/player/PlayerPositionSentEvent.java`
- [x] `PlayerSyncPostEvent` — `src/main/java/klodovka/klaifmvp/event/player/PlayerSyncPostEvent.java`
- [x] `PlayerTickEvent` — `src/main/java/klodovka/klaifmvp/event/player/PlayerTickEvent.java`
- [x] `PlayerTravelEvent` — `src/main/java/klodovka/klaifmvp/event/player/PlayerTravelEvent.java`

## Batch 40 — `klodovka.klaifmvp.event.render` (2 classes)

- [x] `FinalGuiRenderEvent` — `src/main/java/klodovka/klaifmvp/event/render/FinalGuiRenderEvent.java`
- [x] `Render2DEvent` — `src/main/java/klodovka/klaifmvp/event/render/Render2DEvent.java`

## Batch 41 — `klodovka.klaifmvp.event.screen` (7 classes)

- [x] `Action` — `src/main/java/klodovka/klaifmvp/event/screen/ScreenKeyEvent.java`
- [x] `Action` — `src/main/java/klodovka/klaifmvp/event/screen/ScreenMouseButtonEvent.java`
- [x] `ScreenCloseEvent` — `src/main/java/klodovka/klaifmvp/event/screen/ScreenCloseEvent.java`
- [x] `ScreenKeyEvent` — `src/main/java/klodovka/klaifmvp/event/screen/ScreenKeyEvent.java`
- [x] `ScreenMouseButtonEvent` — `src/main/java/klodovka/klaifmvp/event/screen/ScreenMouseButtonEvent.java`
- [x] `ScreenOpenEvent` — `src/main/java/klodovka/klaifmvp/event/screen/ScreenOpenEvent.java`
- [x] `ScreenRenderEvent` — `src/main/java/klodovka/klaifmvp/event/screen/ScreenRenderEvent.java`

## Batch 42 — `klodovka.klaifmvp.exploit` (3 classes)

- [x] `Stage` — `src/main/java/klodovka/klaifmvp/exploit/TeleportController.java`
- [x] `TeleportController` — `src/main/java/klodovka/klaifmvp/exploit/TeleportController.java`
- [x] `UndergroundClip` — `src/main/java/klodovka/klaifmvp/exploit/UndergroundClip.java`

## Batch 43 — `klodovka.klaifmvp.fakeplayer` (4 classes)

- [x] `FakePlayers` — `src/main/java/klodovka/klaifmvp/fakeplayer/FakePlayers.java`
- [x] `FakeFlight` — `src/main/java/klodovka/klaifmvp/fakeplayer/FakeFlight.java`
- [x] `ElytraFakePlayer` — `src/main/java/klodovka/klaifmvp/fakeplayer/ElytraFakePlayer.java`
- [x] `FakePlayer` — `src/main/java/klodovka/klaifmvp/fakeplayer/FakePlayer.java`

## Batch 44 — `klodovka.klaifmvp.friend` (2 classes)

- [x] `FriendEntry` — `src/main/java/klodovka/klaifmvp/friend/FriendManager.java`
- [x] `FriendManager` — `src/main/java/klodovka/klaifmvp/friend/FriendManager.java`

## Batch 45 — `klodovka.klaifmvp.hud` (30 classes)

- [x] `DynamicIslandHud` — `src/main/java/klodovka/klaifmvp/hud/DynamicIslandHud.java`
- [x] `TargetHud` — `src/main/java/klodovka/klaifmvp/hud/TargetHud.java`
- [x] `Run` — `src/main/java/klodovka/klaifmvp/hud/ScoreboardHud.java`
- [x] `ScoreboardHud` — `src/main/java/klodovka/klaifmvp/hud/ScoreboardHud.java`
- [x] `ServerText` — `src/main/java/klodovka/klaifmvp/hud/WatermarkHud.java`
- [x] `WatermarkHud` — `src/main/java/klodovka/klaifmvp/hud/WatermarkHud.java`
- [x] `AnimatedRow` — `src/main/java/klodovka/klaifmvp/hud/KeybindHud.java`
- [x] `CategoryIcon` — `src/main/java/klodovka/klaifmvp/hud/KeybindHud.java`
- [x] `KeybindHud` — `src/main/java/klodovka/klaifmvp/hud/KeybindHud.java`
- [x] `Row` — `src/main/java/klodovka/klaifmvp/hud/KeybindHud.java`
- [x] `HotbarHud` — `src/main/java/klodovka/klaifmvp/hud/HotbarHud.java`
- [x] `AnimatedRow` — `src/main/java/klodovka/klaifmvp/hud/CooldownHud.java`
- [x] `CooldownHud` — `src/main/java/klodovka/klaifmvp/hud/CooldownHud.java`
- [x] `ItemDraw` — `src/main/java/klodovka/klaifmvp/hud/CooldownHud.java`
- [x] `Row` — `src/main/java/klodovka/klaifmvp/hud/CooldownHud.java`
- [x] `Kind` — `src/main/java/klodovka/klaifmvp/hud/NotificationsHud.java`
- [x] `NotificationsHud` — `src/main/java/klodovka/klaifmvp/hud/NotificationsHud.java`
- [x] `Toast` — `src/main/java/klodovka/klaifmvp/hud/NotificationsHud.java`
- [x] `AnimatedRow` — `src/main/java/klodovka/klaifmvp/hud/StaffHud.java`
- [x] `Row` — `src/main/java/klodovka/klaifmvp/hud/StaffHud.java`
- [x] `StaffHud` — `src/main/java/klodovka/klaifmvp/hud/StaffHud.java`
- [x] `CoordinatesHud` — `src/main/java/klodovka/klaifmvp/hud/CoordinatesHud.java`
- [x] `HudSettingsPanel` — `src/main/java/klodovka/klaifmvp/hud/HudSettingsPanel.java`
- [x] `InventoryHud` — `src/main/java/klodovka/klaifmvp/hud/InventoryHud.java`
- [x] `Card` — `src/main/java/klodovka/klaifmvp/hud/PotionHud.java`
- [x] `PotionHud` — `src/main/java/klodovka/klaifmvp/hud/PotionHud.java`
- [x] `ArmorHud` — `src/main/java/klodovka/klaifmvp/hud/ArmorHud.java`
- [x] `Line` — `src/main/java/klodovka/klaifmvp/hud/ScoreboardLines.java`
- [x] `ScoreboardLines` — `src/main/java/klodovka/klaifmvp/hud/ScoreboardLines.java`
- [x] `Segment` — `src/main/java/klodovka/klaifmvp/hud/ScoreboardLines.java`

## Batch 46 — `klodovka.klaifmvp.hud` (21 classes)

- [x] `TotemHud` — `src/main/java/klodovka/klaifmvp/hud/TotemHud.java`
- [x] `Bubble` — `src/main/java/klodovka/klaifmvp/hud/HealthBubbleGeometry.java`
- [x] `HealthBubbleGeometry` — `src/main/java/klodovka/klaifmvp/hud/HealthBubbleGeometry.java`
- [x] `Light` — `src/main/java/klodovka/klaifmvp/hud/HealthBubbleGeometry.java`
- [x] `Bounds` — `src/main/java/klodovka/klaifmvp/hud/NotificationLayout.java`
- [x] `NotificationLayout` — `src/main/java/klodovka/klaifmvp/hud/NotificationLayout.java`
- [x] `Entry` — `src/main/java/klodovka/klaifmvp/hud/StaffEntries.java`
- [x] `Player` — `src/main/java/klodovka/klaifmvp/hud/StaffEntries.java`
- [x] `StaffEntries` — `src/main/java/klodovka/klaifmvp/hud/StaffEntries.java`
- [x] `Team` — `src/main/java/klodovka/klaifmvp/hud/StaffEntries.java`
- [x] `CooldownValue` — `src/main/java/klodovka/klaifmvp/hud/CooldownValue.java`
- [x] `Bounds` — `src/main/java/klodovka/klaifmvp/hud/HudBoundsRegistry.java`
- [x] `HudBoundsRegistry` — `src/main/java/klodovka/klaifmvp/hud/HudBoundsRegistry.java`
- [x] `HudKeyLabel` — `src/main/java/klodovka/klaifmvp/hud/HudKeyLabel.java`
- [x] `HudVerticalAnchor` — `src/main/java/klodovka/klaifmvp/hud/HudVerticalAnchor.java`
- [x] `TargetEquipmentLayout` — `src/main/java/klodovka/klaifmvp/hud/TargetEquipmentLayout.java`
- [x] `TargetHealthAnimation` — `src/main/java/klodovka/klaifmvp/hud/TargetHealthAnimation.java`
- [x] `Tween` — `src/main/java/klodovka/klaifmvp/hud/TargetHealthAnimation.java`
- [x] `DurabilityWarnings` — `src/main/java/klodovka/klaifmvp/hud/DurabilityWarnings.java`
- [x] `Key` — `src/main/java/klodovka/klaifmvp/hud/DurabilityWarnings.java`
- [x] `StaffPresenceDelta` — `src/main/java/klodovka/klaifmvp/hud/StaffPresenceDelta.java`

## Batch 47 — `klodovka.klaifmvp.i18n` (4 classes)

- [x] `Translations` — `src/main/java/klodovka/klaifmvp/i18n/Translations.java`
- [x] `OptionTranslations` — `src/main/java/klodovka/klaifmvp/i18n/OptionTranslations.java`
- [x] `TranslationCatalog` — `src/main/java/klodovka/klaifmvp/i18n/TranslationCatalog.java`
- [x] `Language` — `src/main/java/klodovka/klaifmvp/i18n/Language.java`

## Batch 48 — `klodovka.klaifmvp.input` (2 classes)

- [x] `KeyNames` — `src/main/java/klodovka/klaifmvp/input/KeyNames.java`
- [x] `InputState` — `src/main/java/klodovka/klaifmvp/input/InputState.java`

## Batch 49 — `klodovka.klaifmvp.inventory` (22 classes)

- [x] `InventoryClicks` — `src/main/java/klodovka/klaifmvp/inventory/InventoryClicks.java`
- [x] `InventorySwap` — `src/main/java/klodovka/klaifmvp/inventory/InventorySwap.java`
- [x] `BundleState` — `src/main/java/klodovka/klaifmvp/inventory/InventoryActionManager.java`
- [x] `InventoryActionManager` — `src/main/java/klodovka/klaifmvp/inventory/InventoryActionManager.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/inventory/InventoryActionManager.java`
- [x] `InventoryActions` — `src/main/java/klodovka/klaifmvp/inventory/InventoryActions.java`
- [x] `InventoryClickCoordinator` — `src/main/java/klodovka/klaifmvp/inventory/InventoryClickCoordinator.java`
- [x] `Scope` — `src/main/java/klodovka/klaifmvp/inventory/InventoryClickCoordinator.java`
- [x] `Session` — `src/main/java/klodovka/klaifmvp/inventory/InventoryClickCoordinator.java`
- [x] `EquipmentSelector` — `src/main/java/klodovka/klaifmvp/inventory/EquipmentSelector.java`
- [x] `Action` — `src/main/java/klodovka/klaifmvp/inventory/ChestQuickActions.java`
- [x] `ChestQuickActions` — `src/main/java/klodovka/klaifmvp/inventory/ChestQuickActions.java`
- [x] `InventoryClickBatch` — `src/main/java/klodovka/klaifmvp/inventory/InventoryClickBatch.java`
- [x] `BorrowedHotbarSlot` — `src/main/java/klodovka/klaifmvp/inventory/BorrowedHotbarSlot.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/inventory/BorrowedHotbarSlot.java`
- [x] `ItemUseTransaction` — `src/main/java/klodovka/klaifmvp/inventory/ItemUseTransaction.java`
- [x] `Mode` — `src/main/java/klodovka/klaifmvp/inventory/ItemUseTransaction.java`
- [x] `InventoryCleanup` — `src/main/java/klodovka/klaifmvp/inventory/InventoryCleanup.java`
- [x] `InventorySlotPicker` — `src/main/java/klodovka/klaifmvp/inventory/InventorySlotPicker.java`
- [x] `ContainerInventory` — `src/main/java/klodovka/klaifmvp/inventory/ContainerInventory.java`
- [x] `BundleItemSearch` — `src/main/java/klodovka/klaifmvp/inventory/BundleItemSearch.java`
- [x] `Match` — `src/main/java/klodovka/klaifmvp/inventory/BundleItemSearch.java`

## Batch 50 — `klodovka.klaifmvp.invsee` (8 classes)

- [x] `Client` — `src/main/java/klodovka/klaifmvp/invsee/InventoryRelayProtocol.java`
- [x] `InventoryRelayProtocol` — `src/main/java/klodovka/klaifmvp/invsee/InventoryRelayProtocol.java`
- [x] `Peer` — `src/main/java/klodovka/klaifmvp/invsee/InventoryRelayProtocol.java`
- [x] `Server` — `src/main/java/klodovka/klaifmvp/invsee/InventoryRelayProtocol.java`
- [x] `InventoryFrame` — `src/main/java/klodovka/klaifmvp/invsee/InventoryFrame.java`
- [x] `RemoteInventoryScreen` — `src/main/java/klodovka/klaifmvp/invsee/RemoteInventoryScreen.java`
- [x] `RemoteInventoryClient` — `src/main/java/klodovka/klaifmvp/invsee/RemoteInventoryClient.java`
- [x] `InventoryCaptureSession` — `src/main/java/klodovka/klaifmvp/invsee/InventoryCaptureSession.java`

## Batch 51 — `klodovka.klaifmvp.irc` (28 classes)

- [x] `Hit` — `src/main/java/klodovka/klaifmvp/irc/IrcScreen.java`
- [x] `IrcScreen` — `src/main/java/klodovka/klaifmvp/irc/IrcScreen.java`
- [x] `Row` — `src/main/java/klodovka/klaifmvp/irc/IrcScreen.java`
- [x] `VoiceMotion` — `src/main/java/klodovka/klaifmvp/irc/IrcScreen.java`
- [x] `IrcClient` — `src/main/java/klodovka/klaifmvp/irc/IrcClient.java`
- [x] `Message` — `src/main/java/klodovka/klaifmvp/irc/IrcClient.java`
- [x] `Presence` — `src/main/java/klodovka/klaifmvp/irc/IrcClient.java`
- [x] `IrcEditBox` — `src/main/java/klodovka/klaifmvp/irc/IrcEditBox.java`
- [x] `Event` — `src/main/java/klodovka/klaifmvp/irc/IrcMessageParser.java`
- [x] `IrcMessageParser` — `src/main/java/klodovka/klaifmvp/irc/IrcMessageParser.java`
- [x] `IrcButton` — `src/main/java/klodovka/klaifmvp/irc/IrcButton.java`
- [x] `VoiceMessageCodec` — `src/main/java/klodovka/klaifmvp/irc/VoiceMessageCodec.java`
- [x] `MicrophoneFactory` — `src/main/java/klodovka/klaifmvp/irc/VoiceMessageRecorder.java`
- [x] `VoiceMessageRecorder` — `src/main/java/klodovka/klaifmvp/irc/VoiceMessageRecorder.java`
- [x] `Holder` — `src/main/java/klodovka/klaifmvp/irc/IrcContacts.java`
- [x] `IrcContacts` — `src/main/java/klodovka/klaifmvp/irc/IrcContacts.java`
- [x] `VoiceWaveform` — `src/main/java/klodovka/klaifmvp/irc/VoiceWaveform.java`
- [x] `MessageScrollAnchor` — `src/main/java/klodovka/klaifmvp/irc/MessageScrollAnchor.java`
- [x] `BlockedContacts` — `src/main/java/klodovka/klaifmvp/irc/BlockedContacts.java`
- [x] `Holder` — `src/main/java/klodovka/klaifmvp/irc/BlockedContacts.java`
- [x] `IrcInbox` — `src/main/java/klodovka/klaifmvp/irc/IrcInbox.java`
- [x] `Notice` — `src/main/java/klodovka/klaifmvp/irc/IrcInbox.java`
- [x] `Exit` — `src/main/java/klodovka/klaifmvp/irc/IrcPanelAnimation.java`
- [x] `IrcPanelAnimation` — `src/main/java/klodovka/klaifmvp/irc/IrcPanelAnimation.java`
- [x] `Mode` — `src/main/java/klodovka/klaifmvp/irc/IrcPanelAnimation.java`
- [x] `IrcNotifications` — `src/main/java/klodovka/klaifmvp/irc/IrcNotifications.java`
- [x] `IrcPreview` — `src/main/java/klodovka/klaifmvp/irc/IrcPreview.java`
- [x] `IrcDisplayText` — `src/main/java/klodovka/klaifmvp/irc/IrcDisplayText.java`

## Batch 52 — `klodovka.klaifmvp.lifecycle` (4 classes)

- [x] `ExecutorShutdown` — `src/main/java/klodovka/klaifmvp/lifecycle/ExecutorShutdown.java`
- [x] `CloseableGate` — `src/main/java/klodovka/klaifmvp/lifecycle/CloseableGate.java`
- [x] `ResourceTransition` — `src/main/java/klodovka/klaifmvp/lifecycle/ResourceTransition.java`
- [x] `Scope` — `src/main/java/klodovka/klaifmvp/lifecycle/ResourceTransition.java`

## Batch 53 — `klodovka.klaifmvp.minigame.chicken` (13 classes)

- [x] `ChickenGunGeometry` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunGeometry.java`
- [x] `Mesh` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunGeometry.java`
- [x] `ChickenGunHud` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunHud.java`
- [x] `ChickenGunRenderer` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunRenderer.java`
- [x] `Damage` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunRenderer.java`
- [x] `Label` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunRenderer.java`
- [x] `ChickenGunScreen` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunScreen.java`
- [x] `Actor` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunSession.java`
- [x] `ChickenGunSession` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunSession.java`
- [x] `Frame` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunSession.java`
- [x] `Frames` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunSession.java`
- [x] `Input` — `src/main/java/klodovka/klaifmvp/minigame/chicken/ChickenGunSession.java`
- [x] `WeaponType` — `src/main/java/klodovka/klaifmvp/minigame/chicken/WeaponType.java`

## Batch 54 — `klodovka.klaifmvp.mixin` (30 classes)

- [x] `FirstPersonHandsMixin` — `src/main/java/klodovka/klaifmvp/mixin/FirstPersonHandsMixin.java`
- [x] `ContainerActionsMixin` — `src/main/java/klodovka/klaifmvp/mixin/ContainerActionsMixin.java`
- [x] `LoadingOverlayMixin` — `src/main/java/klodovka/klaifmvp/mixin/LoadingOverlayMixin.java`
- [x] `HudLayoutMixin` — `src/main/java/klodovka/klaifmvp/mixin/HudLayoutMixin.java`
- [x] `DaamkyScoreEntry` — `src/main/java/klodovka/klaifmvp/mixin/HudLayoutMixin.java`
- [x] `DaamkySegment` — `src/main/java/klodovka/klaifmvp/mixin/HudLayoutMixin.java`
- [x] `DaamkyTextExtent` — `src/main/java/klodovka/klaifmvp/mixin/HudLayoutMixin.java`
- [x] `ClientWorldEffectsMixin` — `src/main/java/klodovka/klaifmvp/mixin/ClientWorldEffectsMixin.java`
- [x] `PlayerTabLayoutMixin` — `src/main/java/klodovka/klaifmvp/mixin/PlayerTabLayoutMixin.java`
- [x] `ChatScreenMixin` — `src/main/java/klodovka/klaifmvp/mixin/ChatScreenMixin.java`
- [x] `MouseHandlerMixin` — `src/main/java/klodovka/klaifmvp/mixin/MouseHandlerMixin.java`
- [x] `SpawnerRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/SpawnerRendererMixin.java`
- [x] `ChatComponentMixin` — `src/main/java/klodovka/klaifmvp/mixin/ChatComponentMixin.java`
- [x] `DirectoryListerMixin` — `src/main/java/klodovka/klaifmvp/mixin/DirectoryListerMixin.java`
- [x] `LocalPlayerEventsMixin` — `src/main/java/klodovka/klaifmvp/mixin/LocalPlayerEventsMixin.java`
- [x] `EntityMovementMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityMovementMixin.java`
- [x] `CameraMixin` — `src/main/java/klodovka/klaifmvp/mixin/CameraMixin.java`
- [x] `ItemEntityRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/ItemEntityRendererMixin.java`
- [x] `EntityRenderDispatchMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityRenderDispatchMixin.java`
- [x] `GuiBackdropMixin` — `src/main/java/klodovka/klaifmvp/mixin/GuiBackdropMixin.java`
- [x] `ScreenBackgroundMixin` — `src/main/java/klodovka/klaifmvp/mixin/ScreenBackgroundMixin.java`
- [x] `ParticleOptimizationMixin` — `src/main/java/klodovka/klaifmvp/mixin/ParticleOptimizationMixin.java`
- [x] `ConnectionMixin` — `src/main/java/klodovka/klaifmvp/mixin/ConnectionMixin.java`
- [x] `MinecraftLifecycleMixin` — `src/main/java/klodovka/klaifmvp/mixin/MinecraftLifecycleMixin.java`
- [x] `MineProcessMixin` — `src/main/java/klodovka/klaifmvp/mixin/MineProcessMixin.java`
- [x] `GameModeInteractionsMixin` — `src/main/java/klodovka/klaifmvp/mixin/GameModeInteractionsMixin.java`
- [x] `LivingEntityMovementMixin` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntityMovementMixin.java`
- [x] `ConnectScreenMixin` — `src/main/java/klodovka/klaifmvp/mixin/ConnectScreenMixin.java`
- [x] `GlTextureBufferBindingMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlTextureBufferBindingMixin.java`
- [x] `RenderTypesMixin` — `src/main/java/klodovka/klaifmvp/mixin/RenderTypesMixin.java`

## Batch 55 — `klodovka.klaifmvp.mixin` (30 classes)

- [x] `TimerMixin` — `src/main/java/klodovka/klaifmvp/mixin/TimerMixin.java`
- [x] `BufferBuilderFastPathMixin` — `src/main/java/klodovka/klaifmvp/mixin/BufferBuilderFastPathMixin.java`
- [x] `ItemModelGeneratorMixin` — `src/main/java/klodovka/klaifmvp/mixin/ItemModelGeneratorMixin.java`
- [x] `LightmapRenderStateExtractorMixin` — `src/main/java/klodovka/klaifmvp/mixin/LightmapRenderStateExtractorMixin.java`
- [x] `QuadParticleGroupMixin` — `src/main/java/klodovka/klaifmvp/mixin/QuadParticleGroupMixin.java`
- [x] `ScreenEventsMixin` — `src/main/java/klodovka/klaifmvp/mixin/ScreenEventsMixin.java`
- [x] `LivingEntitySkinAtlasMixin` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntitySkinAtlasMixin.java`
- [x] `ModelAnimationOptimizationMixin` — `src/main/java/klodovka/klaifmvp/mixin/ModelAnimationOptimizationMixin.java`
- [x] `ModelMixin` — `src/main/java/klodovka/klaifmvp/mixin/ModelMixin.java`
- [x] `OnlineServerEntryMixin` — `src/main/java/klodovka/klaifmvp/mixin/OnlineServerEntryMixin.java`
- [x] `PlayerMovementInputMixin` — `src/main/java/klodovka/klaifmvp/mixin/PlayerMovementInputMixin.java`
- [x] `ChestRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/ChestRendererMixin.java`
- [x] `FireworkRocketEntityMixin` — `src/main/java/klodovka/klaifmvp/mixin/FireworkRocketEntityMixin.java`
- [x] `CommandSuggestionsMixin` — `src/main/java/klodovka/klaifmvp/mixin/CommandSuggestionsMixin.java`
- [x] `GameRendererEffectsMixin` — `src/main/java/klodovka/klaifmvp/mixin/GameRendererEffectsMixin.java`
- [x] `AvatarCosmeticsMixin` — `src/main/java/klodovka/klaifmvp/mixin/AvatarCosmeticsMixin.java`
- [x] `BayonetHandMixin` — `src/main/java/klodovka/klaifmvp/mixin/BayonetHandMixin.java`
- [x] `BlockStateBaseMixin` — `src/main/java/klodovka/klaifmvp/mixin/BlockStateBaseMixin.java`
- [x] `BlockableEventLoopMixin` — `src/main/java/klodovka/klaifmvp/mixin/BlockableEventLoopMixin.java`
- [x] `FramerateLimitTrackerMixin` — `src/main/java/klodovka/klaifmvp/mixin/FramerateLimitTrackerMixin.java`
- [x] `LevelMixin` — `src/main/java/klodovka/klaifmvp/mixin/LevelMixin.java`
- [x] `ParticleEngineMixin` — `src/main/java/klodovka/klaifmvp/mixin/ParticleEngineMixin.java`
- [x] `BossHealthLayoutMixin` — `src/main/java/klodovka/klaifmvp/mixin/BossHealthLayoutMixin.java`
- [x] `GlFramebufferBindingMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlFramebufferBindingMixin.java`
- [x] `GlRenderPipelineMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlRenderPipelineMixin.java`
- [x] `GuiHudLayerMixin` — `src/main/java/klodovka/klaifmvp/mixin/GuiHudLayerMixin.java`
- [x] `KeyboardInputMixin` — `src/main/java/klodovka/klaifmvp/mixin/KeyboardInputMixin.java`
- [x] `LivingEntityHandsMixin` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntityHandsMixin.java`
- [x] `PacketDecoderMixin` — `src/main/java/klodovka/klaifmvp/mixin/PacketDecoderMixin.java`
- [x] `TrueTypeFontLifecycleMixin` — `src/main/java/klodovka/klaifmvp/mixin/TrueTypeFontLifecycleMixin.java`

## Batch 56 — `klodovka.klaifmvp.mixin` (30 classes)

- [x] `BayonetOffhandStateMixin` — `src/main/java/klodovka/klaifmvp/mixin/BayonetOffhandStateMixin.java`
- [x] `BlockEntityLightingAccessor` — `src/main/java/klodovka/klaifmvp/mixin/BlockEntityLightingAccessor.java`
- [x] `ClientPositionResolverMixin` — `src/main/java/klodovka/klaifmvp/mixin/ClientPositionResolverMixin.java`
- [x] `EntityGlowInvoker` — `src/main/java/klodovka/klaifmvp/mixin/EntityGlowInvoker.java`
- [x] `FirstPersonHandOffsetsMixin` — `src/main/java/klodovka/klaifmvp/mixin/FirstPersonHandOffsetsMixin.java`
- [x] `FrontendGpuDeviceMixin` — `src/main/java/klodovka/klaifmvp/mixin/FrontendGpuDeviceMixin.java`
- [x] `GlslCompilerMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlslCompilerMixin.java`
- [x] `LevelRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/LevelRendererMixin.java`
- [x] `ScreenEffectRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/ScreenEffectRendererMixin.java`
- [x] `BlockEntityVisibilityAccessor` — `src/main/java/klodovka/klaifmvp/mixin/BlockEntityVisibilityAccessor.java`
- [x] `BubbleColumnUpParticleMixin` — `src/main/java/klodovka/klaifmvp/mixin/BubbleColumnUpParticleMixin.java`
- [x] `EmojiSelectionGuiMixin` — `src/main/java/klodovka/klaifmvp/mixin/EmojiSelectionGuiMixin.java`
- [x] `GuiOptimizationMixin` — `src/main/java/klodovka/klaifmvp/mixin/GuiOptimizationMixin.java`
- [x] `HandEditorHitAreaMixin` — `src/main/java/klodovka/klaifmvp/mixin/HandEditorHitAreaMixin.java`
- [x] `ModelApplauseMixin` — `src/main/java/klodovka/klaifmvp/mixin/ModelApplauseMixin.java`
- [x] `OutboundMixin` — `src/main/java/klodovka/klaifmvp/mixin/OutboundMixin.java`
- [x] `ParticleGroupMixin` — `src/main/java/klodovka/klaifmvp/mixin/ParticleGroupMixin.java`
- [x] `StartupShaderSourceMixin` — `src/main/java/klodovka/klaifmvp/mixin/StartupShaderSourceMixin.java`
- [x] `UnbakedMixin` — `src/main/java/klodovka/klaifmvp/mixin/UnbakedMixin.java`
- [x] `BaseSpawnerAndBlockEntityInvoker` — `src/main/java/klodovka/klaifmvp/mixin/BaseSpawnerAndBlockEntityInvoker.java`
- [x] `BotMinecraftMixin` — `src/main/java/klodovka/klaifmvp/mixin/BotMinecraftMixin.java`
- [x] `BufferBuilderFastPathAccessor` — `src/main/java/klodovka/klaifmvp/mixin/BufferBuilderFastPathAccessor.java`
- [x] `ClientLanguageMixin` — `src/main/java/klodovka/klaifmvp/mixin/ClientLanguageMixin.java`
- [x] `ContentsCollectorMixin` — `src/main/java/klodovka/klaifmvp/mixin/ContentsCollectorMixin.java`
- [x] `EntityRotationAccessor` — `src/main/java/klodovka/klaifmvp/mixin/EntityRotationAccessor.java`
- [x] `GameModeBlockAccessor` — `src/main/java/klodovka/klaifmvp/mixin/GameModeBlockAccessor.java`
- [x] `GlDepthClearMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlDepthClearMixin.java`
- [x] `GlStateManagerMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlStateManagerMixin.java`
- [x] `GuiItemAnimationThrottleMixin` — `src/main/java/klodovka/klaifmvp/mixin/GuiItemAnimationThrottleMixin.java`
- [x] `ItemClusterRenderStateMixin` — `src/main/java/klodovka/klaifmvp/mixin/ItemClusterRenderStateMixin.java`

## Batch 57 — `klodovka.klaifmvp.mixin` (30 classes)

- [x] `ItemFeatureRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/ItemFeatureRendererMixin.java`
- [x] `LivingEntityLayerDistanceMixin` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntityLayerDistanceMixin.java`
- [x] `LivingEntityTransformInvoker` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntityTransformInvoker.java`
- [x] `LocalPlayerSprintAccessor` — `src/main/java/klodovka/klaifmvp/mixin/LocalPlayerSprintAccessor.java`
- [x] `OptionInstanceMixin` — `src/main/java/klodovka/klaifmvp/mixin/OptionInstanceMixin.java`
- [x] `PlayerModelMixin` — `src/main/java/klodovka/klaifmvp/mixin/PlayerModelMixin.java`
- [x] `ProtectedFontMixin` — `src/main/java/klodovka/klaifmvp/mixin/ProtectedFontMixin.java`
- [x] `ProtectedGuiTextMixin` — `src/main/java/klodovka/klaifmvp/mixin/ProtectedGuiTextMixin.java`
- [x] `WebBlockMixin` — `src/main/java/klodovka/klaifmvp/mixin/WebBlockMixin.java`
- [x] `AbstractContainerScreenAccessor` — `src/main/java/klodovka/klaifmvp/mixin/AbstractContainerScreenAccessor.java`
- [x] `AvatarSkinDistanceMixin` — `src/main/java/klodovka/klaifmvp/mixin/AvatarSkinDistanceMixin.java`
- [x] `BlockEntityRenderDispatcherMixin` — `src/main/java/klodovka/klaifmvp/mixin/BlockEntityRenderDispatcherMixin.java`
- [x] `ChannelMixin` — `src/main/java/klodovka/klaifmvp/mixin/ChannelMixin.java`
- [x] `ChatRefreshInvoker` — `src/main/java/klodovka/klaifmvp/mixin/ChatRefreshInvoker.java`
- [x] `ContainerEventHandlerMixin` — `src/main/java/klodovka/klaifmvp/mixin/ContainerEventHandlerMixin.java`
- [x] `EntityNameCacheAccessor` — `src/main/java/klodovka/klaifmvp/mixin/EntityNameCacheAccessor.java`
- [x] `EntityWebStateAccessor` — `src/main/java/klodovka/klaifmvp/mixin/EntityWebStateAccessor.java`
- [x] `HandEditorPreviewMixin` — `src/main/java/klodovka/klaifmvp/mixin/HandEditorPreviewMixin.java`
- [x] `ItemEntityGroundAccessor` — `src/main/java/klodovka/klaifmvp/mixin/ItemEntityGroundAccessor.java`
- [x] `ItemEntityGroundMixin` — `src/main/java/klodovka/klaifmvp/mixin/ItemEntityGroundMixin.java`
- [x] `LevelExtractorMixin` — `src/main/java/klodovka/klaifmvp/mixin/LevelExtractorMixin.java`
- [x] `LivingEntityPhysicsAccessor` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntityPhysicsAccessor.java`
- [x] `LocalPlayerPositionAccessor` — `src/main/java/klodovka/klaifmvp/mixin/LocalPlayerPositionAccessor.java`
- [x] `LookBehaviorMixin` — `src/main/java/klodovka/klaifmvp/mixin/LookBehaviorMixin.java`
- [x] `MinecraftAccountAccessor` — `src/main/java/klodovka/klaifmvp/mixin/MinecraftAccountAccessor.java`
- [x] `MinecraftFrameTrackingMixin` — `src/main/java/klodovka/klaifmvp/mixin/MinecraftFrameTrackingMixin.java`
- [x] `PlayerJumpAccessor` — `src/main/java/klodovka/klaifmvp/mixin/PlayerJumpAccessor.java`
- [x] `QuadParticleRenderStateAccessor` — `src/main/java/klodovka/klaifmvp/mixin/QuadParticleRenderStateAccessor.java`
- [x] `StorageAccessor` — `src/main/java/klodovka/klaifmvp/mixin/StorageAccessor.java`
- [x] `TrueTypeFontLibraryAccessor` — `src/main/java/klodovka/klaifmvp/mixin/TrueTypeFontLibraryAccessor.java`

## Batch 58 — `klodovka.klaifmvp.mixin` (30 classes)

- [x] `AbstractClientPlayerMixin` — `src/main/java/klodovka/klaifmvp/mixin/AbstractClientPlayerMixin.java`
- [x] `AbstractContainerMenuAccessor` — `src/main/java/klodovka/klaifmvp/mixin/AbstractContainerMenuAccessor.java`
- [x] `AbstractPackMetadataResourcesMixin` — `src/main/java/klodovka/klaifmvp/mixin/AbstractPackMetadataResourcesMixin.java`
- [x] `AmbienceClockInstance` — `src/main/java/klodovka/klaifmvp/mixin/ClientClockManagerMixin.java`
- [x] `AnimatedItemAtlasMixin` — `src/main/java/klodovka/klaifmvp/mixin/AnimatedItemAtlasMixin.java`
- [x] `AutoToolHandItemMixin` — `src/main/java/klodovka/klaifmvp/mixin/AutoToolHandItemMixin.java`
- [x] `AvatarCosmeticsStateMixin` — `src/main/java/klodovka/klaifmvp/mixin/AvatarCosmeticsStateMixin.java`
- [x] `AvatarDanceAccessor` — `src/main/java/klodovka/klaifmvp/mixin/AvatarDanceAccessor.java`
- [x] `AvatarHatAccessor` — `src/main/java/klodovka/klaifmvp/mixin/AvatarHatAccessor.java`
- [x] `AvatarWingsAccessor` — `src/main/java/klodovka/klaifmvp/mixin/AvatarWingsAccessor.java`
- [x] `BaseSpawnerMixin` — `src/main/java/klodovka/klaifmvp/mixin/BaseSpawnerMixin.java`
- [x] `Blaze3DMixin` — `src/main/java/klodovka/klaifmvp/mixin/Blaze3DMixin.java`
- [x] `BlockColorsMixin` — `src/main/java/klodovka/klaifmvp/mixin/BlockColorsMixin.java`
- [x] `BlockEntityOptimizationMixin` — `src/main/java/klodovka/klaifmvp/mixin/BlockEntityOptimizationMixin.java`
- [x] `BlockEntityRenderStateMixin` — `src/main/java/klodovka/klaifmvp/mixin/BlockEntityRenderStateMixin.java`
- [x] `BlockRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/BlockRendererMixin.java`
- [x] `BlockStateModelSetMixin` — `src/main/java/klodovka/klaifmvp/mixin/BlockStateModelSetMixin.java`
- [x] `BossHealthEventsAccessor` — `src/main/java/klodovka/klaifmvp/mixin/BossHealthEventsAccessor.java`
- [x] `ChatListenerMixin` — `src/main/java/klodovka/klaifmvp/mixin/ChatListenerMixin.java`
- [x] `ClientClockManagerMixin` — `src/main/java/klodovka/klaifmvp/mixin/ClientClockManagerMixin.java`
- [x] `ClientConfigurationPacketListenerImplMixin` — `src/main/java/klodovka/klaifmvp/mixin/ClientConfigurationPacketListenerImplMixin.java`
- [x] `ClientConnectionAccessor` — `src/main/java/klodovka/klaifmvp/mixin/ClientConnectionAccessor.java`
- [x] `ClientDisconnectInvoker` — `src/main/java/klodovka/klaifmvp/mixin/ClientDisconnectInvoker.java`
- [x] `ClientGlideCorrectionMixin` — `src/main/java/klodovka/klaifmvp/mixin/ClientGlideCorrectionMixin.java`
- [x] `ClientInputAccessor` — `src/main/java/klodovka/klaifmvp/mixin/ClientInputAccessor.java`
- [x] `ClientInvseePacketMixin` — `src/main/java/klodovka/klaifmvp/mixin/ClientInvseePacketMixin.java`
- [x] `ClientPredictionAccessor` — `src/main/java/klodovka/klaifmvp/mixin/ClientPredictionAccessor.java`
- [x] `ClientTrapPacketMixin` — `src/main/java/klodovka/klaifmvp/mixin/ClientTrapPacketMixin.java`
- [x] `CooldownInstanceAccessor` — `src/main/java/klodovka/klaifmvp/mixin/CooldownInstanceAccessor.java`
- [x] `CrashReportMixin` — `src/main/java/klodovka/klaifmvp/mixin/CrashReportMixin.java`

## Batch 59 — `klodovka.klaifmvp.mixin` (30 classes)

- [x] `DirectMixin` — `src/main/java/klodovka/klaifmvp/mixin/DirectMixin.java`
- [x] `EntityAnimationAccessor` — `src/main/java/klodovka/klaifmvp/mixin/EntityAnimationAccessor.java`
- [x] `EntityAnimationStateMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityAnimationStateMixin.java`
- [x] `EntityHitboxDebugRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityHitboxDebugRendererMixin.java`
- [x] `EntityNameCacheMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityNameCacheMixin.java`
- [x] `EntityNameCacheRenderMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityNameCacheRenderMixin.java`
- [x] `EntityNameProtectionMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityNameProtectionMixin.java`
- [x] `EntityRenderStateCaptureMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityRenderStateCaptureMixin.java`
- [x] `EntityRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityRendererMixin.java`
- [x] `EntityRotationMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntityRotationMixin.java`
- [x] `EntitySourceAccessor` — `src/main/java/klodovka/klaifmvp/mixin/EntitySourceAccessor.java`
- [x] `EntitySourceMixin` — `src/main/java/klodovka/klaifmvp/mixin/EntitySourceMixin.java`
- [x] `EntityStuckSpeedAccessor` — `src/main/java/klodovka/klaifmvp/mixin/EntityStuckSpeedAccessor.java`
- [x] `FirstPersonHandHeightAccessor` — `src/main/java/klodovka/klaifmvp/mixin/FirstPersonHandHeightAccessor.java`
- [x] `FishingHookBitingAccessor` — `src/main/java/klodovka/klaifmvp/mixin/FishingHookBitingAccessor.java`
- [x] `FishingHookPullMixin` — `src/main/java/klodovka/klaifmvp/mixin/FishingHookPullMixin.java`
- [x] `FontManagerMixin` — `src/main/java/klodovka/klaifmvp/mixin/FontManagerMixin.java`
- [x] `FontTextCacheMixin` — `src/main/java/klodovka/klaifmvp/mixin/FontTextCacheMixin.java`
- [x] `FrameBufferCacheMixin` — `src/main/java/klodovka/klaifmvp/mixin/FrameBufferCacheMixin.java`
- [x] `GameRendererHudOptimizationMixin` — `src/main/java/klodovka/klaifmvp/mixin/GameRendererHudOptimizationMixin.java`
- [x] `GlDeviceMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlDeviceMixin.java`
- [x] `GlFrameFenceMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlFrameFenceMixin.java`
- [x] `GlyphMixin` — `src/main/java/klodovka/klaifmvp/mixin/GlyphMixin.java`
- [x] `GuiExtractorStateAccessor` — `src/main/java/klodovka/klaifmvp/mixin/GuiExtractorStateAccessor.java`
- [x] `GuiHudLayerAccessor` — `src/main/java/klodovka/klaifmvp/mixin/GuiHudLayerAccessor.java`
- [x] `GuiHudTargetMixin` — `src/main/java/klodovka/klaifmvp/mixin/GuiHudTargetMixin.java`
- [x] `GuiItemAtlasAllocatorMixin` — `src/main/java/klodovka/klaifmvp/mixin/GuiItemAtlasAllocatorMixin.java`
- [x] `GuiItemRefreshMixin` — `src/main/java/klodovka/klaifmvp/mixin/GuiItemRefreshMixin.java`
- [x] `GuiLifecycleMixin` — `src/main/java/klodovka/klaifmvp/mixin/GuiLifecycleMixin.java`
- [x] `HoldMyItemsActivationMixin` — `src/main/java/klodovka/klaifmvp/mixin/HoldMyItemsActivationMixin.java`

## Batch 60 — `klodovka.klaifmvp.mixin` (30 classes)

- [x] `HudLiveOverlayMixin` — `src/main/java/klodovka/klaifmvp/mixin/HudLiveOverlayMixin.java`
- [x] `HudOverlayOptimizationMixin` — `src/main/java/klodovka/klaifmvp/mixin/HudOverlayOptimizationMixin.java`
- [x] `HumanoidModelMixin` — `src/main/java/klodovka/klaifmvp/mixin/HumanoidModelMixin.java`
- [x] `IconSetMixin` — `src/main/java/klodovka/klaifmvp/mixin/IconSetMixin.java`
- [x] `InventoryScreenMixin` — `src/main/java/klodovka/klaifmvp/mixin/InventoryScreenMixin.java`
- [x] `ItemCooldownsAccessor` — `src/main/java/klodovka/klaifmvp/mixin/ItemCooldownsAccessor.java`
- [x] `ItemModelResolverMixin` — `src/main/java/klodovka/klaifmvp/mixin/ItemModelResolverMixin.java`
- [x] `ItemStackBoundsMixin` — `src/main/java/klodovka/klaifmvp/mixin/ItemStackBoundsMixin.java`
- [x] `JackHeadRenderMixin` — `src/main/java/klodovka/klaifmvp/mixin/JackHeadRenderMixin.java`
- [x] `KeyMappingAccessor` — `src/main/java/klodovka/klaifmvp/mixin/KeyMappingAccessor.java`
- [x] `KeyboardHandlerMixin` — `src/main/java/klodovka/klaifmvp/mixin/KeyboardHandlerMixin.java`
- [x] `LayerRenderStateAccessor` — `src/main/java/klodovka/klaifmvp/mixin/LayerRenderStateAccessor.java`
- [x] `LibraryMixin` — `src/main/java/klodovka/klaifmvp/mixin/LibraryMixin.java`
- [x] `LightEngineAccessor` — `src/main/java/klodovka/klaifmvp/mixin/LightEngineAccessor.java`
- [x] `ListenerAndPacketMixin` — `src/main/java/klodovka/klaifmvp/mixin/ListenerAndPacketMixin.java`
- [x] `LivingEntityApplauseAccessor` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntityApplauseAccessor.java`
- [x] `LivingEntityApplauseMixin` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntityApplauseMixin.java`
- [x] `LivingEntityGlideVelocityMixin` — `src/main/java/klodovka/klaifmvp/mixin/LivingEntityGlideVelocityMixin.java`
- [x] `MenuScreensInvoker` — `src/main/java/klodovka/klaifmvp/mixin/MenuScreensInvoker.java`
- [x] `MinecraftServerAccessor` — `src/main/java/klodovka/klaifmvp/mixin/MinecraftServerAccessor.java`
- [x] `MobEffectFogEnvironmentMixin` — `src/main/java/klodovka/klaifmvp/mixin/MobEffectFogEnvironmentMixin.java`
- [x] `ModelPartCubeCollectionAccessor` — `src/main/java/klodovka/klaifmvp/mixin/ModelPartCubeCollectionAccessor.java`
- [x] `ModelPartCubesAccessor` — `src/main/java/klodovka/klaifmvp/mixin/ModelPartCubesAccessor.java`
- [x] `ModelPreparationInvoker` — `src/main/java/klodovka/klaifmvp/mixin/ModelPreparationInvoker.java`
- [x] `MultiplayerBrowserMixin` — `src/main/java/klodovka/klaifmvp/mixin/MultiplayerBrowserMixin.java`
- [x] `MultiplayerProxyButtonMixin` — `src/main/java/klodovka/klaifmvp/mixin/MultiplayerProxyButtonMixin.java`
- [x] `MultiplayerServerListAccessor` — `src/main/java/klodovka/klaifmvp/mixin/MultiplayerServerListAccessor.java`
- [x] `NvidiaWorkaroundsMixin` — `src/main/java/klodovka/klaifmvp/mixin/NvidiaWorkaroundsMixin.java`
- [x] `OptionsMixin` — `src/main/java/klodovka/klaifmvp/mixin/OptionsMixin.java`
- [x] `PMixin` — `src/main/java/klodovka/klaifmvp/mixin/PMixin.java`

## Batch 61 — `klodovka.klaifmvp.mixin` (16 classes)

- [x] `ParticlePositionAccessor` — `src/main/java/klodovka/klaifmvp/mixin/ParticlePositionAccessor.java`
- [x] `PistonHeadRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/PistonHeadRendererMixin.java`
- [x] `PlayerPoseMixin` — `src/main/java/klodovka/klaifmvp/mixin/PlayerPoseMixin.java`
- [x] `PlayerTabHeaderAccessor` — `src/main/java/klodovka/klaifmvp/mixin/PlayerTabHeaderAccessor.java`
- [x] `PreferredGraphicsApiMixin` — `src/main/java/klodovka/klaifmvp/mixin/PreferredGraphicsApiMixin.java`
- [x] `RenderPipelinesMixin` — `src/main/java/klodovka/klaifmvp/mixin/RenderPipelinesMixin.java`
- [x] `RenderTargetMixin` — `src/main/java/klodovka/klaifmvp/mixin/RenderTargetMixin.java`
- [x] `RenderTypeFeatureRendererInvoker` — `src/main/java/klodovka/klaifmvp/mixin/RenderTypeFeatureRendererInvoker.java`
- [x] `ServerSelectionListMixin` — `src/main/java/klodovka/klaifmvp/mixin/ServerSelectionListMixin.java`
- [x] `SpriteContentsAccessor` — `src/main/java/klodovka/klaifmvp/mixin/SpriteContentsAccessor.java`
- [x] `SystemReportMixin` — `src/main/java/klodovka/klaifmvp/mixin/SystemReportMixin.java`
- [x] `ThrownEnderpearlMixin` — `src/main/java/klodovka/klaifmvp/mixin/ThrownEnderpearlMixin.java`
- [x] `TrueTypeGlyphFontAccessor` — `src/main/java/klodovka/klaifmvp/mixin/TrueTypeGlyphFontAccessor.java`
- [x] `TrueTypeGlyphProviderDefinitionMixin` — `src/main/java/klodovka/klaifmvp/mixin/TrueTypeGlyphProviderDefinitionMixin.java`
- [x] `VertexConsumerUtilsMixin` — `src/main/java/klodovka/klaifmvp/mixin/VertexConsumerUtilsMixin.java`
- [x] `WeatherEffectRendererMixin` — `src/main/java/klodovka/klaifmvp/mixin/WeatherEffectRendererMixin.java`

## Batch 62 — `klodovka.klaifmvp.module` (5 classes)

- [x] `ModuleManager` — `src/main/java/klodovka/klaifmvp/module/ModuleManager.java`
- [x] `Module` — `src/main/java/klodovka/klaifmvp/module/Module.java`
- [x] `ModuleEnableException` — `src/main/java/klodovka/klaifmvp/module/ModuleEnableException.java`
- [x] `BindMode` — `src/main/java/klodovka/klaifmvp/module/BindMode.java`
- [x] `ModuleCategory` — `src/main/java/klodovka/klaifmvp/module/ModuleCategory.java`

## Batch 63 — `klodovka.klaifmvp.module.impl` (30 classes)

- [x] `CachedName` — `src/main/java/klodovka/klaifmvp/module/impl/visual/NameTagsModule.java`
- [x] `GroupedItemEntry` — `src/main/java/klodovka/klaifmvp/module/impl/visual/NameTagsModule.java`
- [x] `ItemCluster` — `src/main/java/klodovka/klaifmvp/module/impl/visual/NameTagsModule.java`
- [x] `NameSegment` — `src/main/java/klodovka/klaifmvp/module/impl/visual/NameTagsModule.java`
- [x] `NameTagsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/NameTagsModule.java`
- [x] `PillData` — `src/main/java/klodovka/klaifmvp/module/impl/visual/NameTagsModule.java`
- [x] `Privilege` — `src/main/java/klodovka/klaifmvp/module/impl/visual/NameTagsModule.java`
- [x] `KeyFinderModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/KeyFinderModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/player/KeyFinderModule.java`
- [x] `TargetType` — `src/main/java/klodovka/klaifmvp/module/impl/player/KeyFinderModule.java`
- [x] `AuraModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AuraModule.java`
- [x] `AuctionHelperModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AuctionHelperModule.java`
- [x] `AuctionServer` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AuctionHelperModule.java`
- [x] `SlotPrice` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AuctionHelperModule.java`
- [x] `InventoryThrowState` — `src/main/java/klodovka/klaifmvp/module/impl/combat/TargetPearlModule.java`
- [x] `SimulationResult` — `src/main/java/klodovka/klaifmvp/module/impl/combat/TargetPearlModule.java`
- [x] `TargetPearlModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/TargetPearlModule.java`
- [x] `CreeperFarmModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/CreeperFarmModule.java`
- [x] `FarmSignals` — `src/main/java/klodovka/klaifmvp/module/impl/pve/CreeperFarmModule.java`
- [x] `FarmStats` — `src/main/java/klodovka/klaifmvp/module/impl/pve/CreeperFarmModule.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/module/impl/pve/CreeperFarmModule.java`
- [x] `UnloadStep` — `src/main/java/klodovka/klaifmvp/module/impl/pve/CreeperFarmModule.java`
- [x] `AppleFarmerModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AppleFarmerModule.java`
- [x] `FarmerSignals` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AppleFarmerModule.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AppleFarmerModule.java`
- [x] `StorageKind` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AppleFarmerModule.java`
- [x] `Lines` — `src/main/java/klodovka/klaifmvp/module/impl/visual/SkeletonESPModule.java`
- [x] `MatrixStack` — `src/main/java/klodovka/klaifmvp/module/impl/visual/SkeletonESPModule.java`
- [x] `Segment` — `src/main/java/klodovka/klaifmvp/module/impl/visual/SkeletonESPModule.java`
- [x] `SkeletonESPModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/SkeletonESPModule.java`

## Batch 64 — `klodovka.klaifmvp.module.impl` (30 classes)

- [x] `SkeletonGizmo` — `src/main/java/klodovka/klaifmvp/module/impl/visual/SkeletonESPModule.java`
- [x] `ArrowState` — `src/main/java/klodovka/klaifmvp/module/impl/visual/ArrowsModule.java`
- [x] `ArrowsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/ArrowsModule.java`
- [x] `CrystalAuraModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/CrystalAuraModule.java`
- [x] `PendingDamage` — `src/main/java/klodovka/klaifmvp/module/impl/combat/CrystalAuraModule.java`
- [x] `PendingVisual` — `src/main/java/klodovka/klaifmvp/module/impl/combat/CrystalAuraModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/player/TeleportAncientDebrisModule.java`
- [x] `TeleportAncientDebrisModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/TeleportAncientDebrisModule.java`
- [x] `SuperFireworkModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/SuperFireworkModule.java`
- [x] `CrosshairModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/CrosshairModule.java`
- [x] `AutoWardenModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoWardenModule.java`
- [x] `ContainerUpdate` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoWardenModule.java`
- [x] `ZoneGizmo` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoWardenModule.java`
- [x] `BpFarmModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/BpFarmModule.java`
- [x] `CraftSubState` — `src/main/java/klodovka/klaifmvp/module/impl/misc/BpFarmModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/misc/BpFarmModule.java`
- [x] `ParticlesModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/ParticlesModule.java`
- [x] `AutoMineModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoMineModule.java`
- [x] `LocalTargetScan` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoMineModule.java`
- [x] `Status` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoMineModule.java`
- [x] `TargetHit` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoMineModule.java`
- [x] `NoClipModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/NoClipModule.java`
- [x] `GodModeModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/GodModeModule.java`
- [x] `InventoryClick` — `src/main/java/klodovka/klaifmvp/module/impl/misc/GodModeModule.java`
- [x] `Stage` — `src/main/java/klodovka/klaifmvp/module/impl/misc/GodModeModule.java`
- [x] `NoWebModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/NoWebModule.java`
- [x] `AutoBrewModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoBrewModule.java`
- [x] `Contents` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoBrewModule.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoBrewModule.java`
- [x] `Stand` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoBrewModule.java`

## Batch 65 — `klodovka.klaifmvp.module.impl` (30 classes)

- [x] `Transfer` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoBrewModule.java`
- [x] `AnyDeskModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AnyDeskModule.java`
- [x] `AutoSwapModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AutoSwapModule.java`
- [x] `Rank` — `src/main/java/klodovka/klaifmvp/module/impl/misc/StreamerModeModule.java`
- [x] `Segment` — `src/main/java/klodovka/klaifmvp/module/impl/misc/StreamerModeModule.java`
- [x] `StreamerModeModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/StreamerModeModule.java`
- [x] `BowAimbotModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/BowAimbotModule.java`
- [x] `AutoTradeModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoTradeModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoTradeModule.java`
- [x] `Forecast` — `src/main/java/klodovka/klaifmvp/module/impl/visual/TrajectoriesModule.java`
- [x] `Landing` — `src/main/java/klodovka/klaifmvp/module/impl/visual/TrajectoriesModule.java`
- [x] `TrajectoriesModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/TrajectoriesModule.java`
- [x] `TrajectoryStep` — `src/main/java/klodovka/klaifmvp/module/impl/visual/TrajectoriesModule.java`
- [x] `AnchorAuraModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AnchorAuraModule.java`
- [x] `Plan` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AnchorAuraModule.java`
- [x] `ChatAttempt` — `src/main/java/klodovka/klaifmvp/module/impl/misc/KillMessageModule.java`
- [x] `FireworkESPModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/FireworkESPModule.java`
- [x] `KillMessageModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/KillMessageModule.java`
- [x] `Mark` — `src/main/java/klodovka/klaifmvp/module/impl/visual/FireworkESPModule.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/module/impl/movement/SpearExploitModule.java`
- [x] `SpearExploitModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/SpearExploitModule.java`
- [x] `AutoCrafterModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoCrafterModule.java`
- [x] `ChestKind` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoCrafterModule.java`
- [x] `Placement` — `src/main/java/klodovka/klaifmvp/module/impl/movement/ScaffoldModule.java`
- [x] `ScaffoldModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/ScaffoldModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoCrafterModule.java`
- [x] `FreeCamModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/FreeCamModule.java`
- [x] `GriefJoinerModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/GriefJoinerModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/movement/TpLootModule.java`
- [x] `TpLootModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/TpLootModule.java`

## Batch 66 — `klodovka.klaifmvp.module.impl` (30 classes)

- [x] `WebTrapModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/WebTrapModule.java`
- [x] `ActiveUse` — `src/main/java/klodovka/klaifmvp/module/impl/misc/UseTrackerModule.java`
- [x] `UseTrackerModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/UseTrackerModule.java`
- [x] `AntiTotemExploitModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AntiTotemExploitModule.java`
- [x] `AutoArmorModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoArmorModule.java`
- [x] `ScoredSlot` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoArmorModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AntiTotemExploitModule.java`
- [x] `Upgrade` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoArmorModule.java`
- [x] `AutoToolModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/AutoToolModule.java`
- [x] `ElytraHelperModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ElytraHelperModule.java`
- [x] `HeadSwapModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/HeadSwapModule.java`
- [x] `AmbienceModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/AmbienceModule.java`
- [x] `AutoPotionModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AutoPotionModule.java`
- [x] `CrystalBlockerModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/CrystalBlockerModule.java`
- [x] `JesusModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/JesusModule.java`
- [x] `LandingPlan` — `src/main/java/klodovka/klaifmvp/module/impl/movement/JesusModule.java`
- [x] `GrimGlideModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/GrimGlideModule.java`
- [x] `SnowTrapModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/SnowTrapModule.java`
- [x] `Action` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoUseModule.java`
- [x] `AutoUseModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoUseModule.java`
- [x] `TriggerBotModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/TriggerBotModule.java`
- [x] `NukerModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/NukerModule.java`
- [x] `AspectRatioModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/AspectRatioModule.java`
- [x] `MaceHelperModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/MaceHelperModule.java`
- [x] `AutoDuelModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AutoDuelModule.java`
- [x] `CriticalsModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/CriticalsModule.java`
- [x] `AutoAuthModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoAuthModule.java`
- [x] `BaseFinderModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/BaseFinderModule.java`
- [x] `AntiAFKModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/AntiAFKModule.java`
- [x] `AudioSettings` — `src/main/java/klodovka/klaifmvp/module/impl/misc/BassSoundModule.java`

## Batch 67 — `klodovka.klaifmvp.module.impl` (30 classes)

- [x] `BassSoundModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/BassSoundModule.java`
- [x] `ClanInvestModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/ClanInvestModule.java`
- [x] `ItemScrollerModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ItemScrollerModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/pve/ClanInvestModule.java`
- [x] `AutoSellModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AutoSellModule.java`
- [x] `AutoTotemModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AutoTotemModule.java`
- [x] `BundlePearl` — `src/main/java/klodovka/klaifmvp/module/impl/player/ClickPearlModule.java`
- [x] `ClickPearlModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/ClickPearlModule.java`
- [x] `Phase` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AutoSellModule.java`
- [x] `Transfer` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AutoSellModule.java`
- [x] `AimingItemsModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/AimingItemsModule.java`
- [x] `Attack` — `src/main/java/klodovka/klaifmvp/module/impl/visual/HitEffectModule.java`
- [x] `AutoFishModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/AutoFishModule.java`
- [x] `AutoTpLootModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoTpLootModule.java`
- [x] `Burst` — `src/main/java/klodovka/klaifmvp/module/impl/visual/HitEffectModule.java`
- [x] `FishingState` — `src/main/java/klodovka/klaifmvp/module/impl/player/AutoFishModule.java`
- [x] `FullBrightModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/FullBrightModule.java`
- [x] `HitEffectModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/HitEffectModule.java`
- [x] `RodCandidate` — `src/main/java/klodovka/klaifmvp/module/impl/player/AutoFishModule.java`
- [x] `SplashSignal` — `src/main/java/klodovka/klaifmvp/module/impl/player/AutoFishModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AutoTpLootModule.java`
- [x] `FoundItem` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ServerHelperModule.java`
- [x] `HUDModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/HUDModule.java`
- [x] `HelloweenFarmModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/HelloweenFarmModule.java`
- [x] `ItemSummary` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ServerHelperModule.java`
- [x] `PendingAction` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ServerHelperModule.java`
- [x] `PopChamsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/PopChamsModule.java`
- [x] `QuickAction` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ServerHelperModule.java`
- [x] `QuickUseEntry` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ServerHelperModule.java`
- [x] `ReallyWorldAction` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ServerHelperModule.java`

## Batch 68 — `klodovka.klaifmvp.module.impl` (30 classes)

- [x] `ServerHelperModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ServerHelperModule.java`
- [x] `Snapshot` — `src/main/java/klodovka/klaifmvp/module/impl/visual/PopChamsModule.java`
- [x] `FastBreakModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/FastBreakModule.java`
- [x] `QueuedRequest` — `src/main/java/klodovka/klaifmvp/module/impl/pve/SynchronizationModule.java`
- [x] `SynchronizationModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/SynchronizationModule.java`
- [x] `VelocityModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/VelocityModule.java`
- [x] `CosmeticsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/CosmeticsModule.java`
- [x] `BoundingBoxGizmo` — `src/main/java/klodovka/klaifmvp/module/impl/combat/HitBoxesModule.java`
- [x] `Circle` — `src/main/java/klodovka/klaifmvp/module/impl/visual/JumpCirclesModule.java`
- [x] `FreeLookModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/FreeLookModule.java`
- [x] `GlobalsModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/GlobalsModule.java`
- [x] `HitBoxesModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/HitBoxesModule.java`
- [x] `JumpCirclesModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/JumpCirclesModule.java`
- [x] `Act` — `src/main/java/klodovka/klaifmvp/module/impl/visual/KillApplauseModule.java`
- [x] `AirPlacerModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/AirPlacerModule.java`
- [x] `KillApplauseModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/KillApplauseModule.java`
- [x] `ArrowSwapModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/ArrowSwapModule.java`
- [x] `AutoClickerModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AutoClickerModule.java`
- [x] `AirStuckModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/AirStuckModule.java`
- [x] `ScoreboardHealthModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ScoreboardHealthModule.java`
- [x] `SpiderModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/SpiderModule.java`
- [x] `AutoLeaveModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/AutoLeaveModule.java`
- [x] `DelayedPacket` — `src/main/java/klodovka/klaifmvp/module/impl/combat/ElytraResolverModule.java`
- [x] `ElytraResolverModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/ElytraResolverModule.java`
- [x] `ElytraTargetModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/ElytraTargetModule.java`
- [x] `StrafeModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/StrafeModule.java`
- [x] `AuctionRelistModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AuctionRelistModule.java`
- [x] `AutoBuyModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AutoBuyModule.java`
- [x] `BetterMinecraftModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/BetterMinecraftModule.java`
- [x] `BoxModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/BoxModule.java`

## Batch 69 — `klodovka.klaifmvp.module.impl` (30 classes)

- [x] `CrystalOptimizerModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/CrystalOptimizerModule.java`
- [x] `StaffCheckerRWModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/StaffCheckerRWModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/pve/AuctionRelistModule.java`
- [x] `ToggleSoundsModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ToggleSoundsModule.java`
- [x] `AutoRespawnModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/AutoRespawnModule.java`
- [x] `ClanUpgradeModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/ClanUpgradeModule.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/module/impl/pve/ClanUpgradeModule.java`
- [x] `AutoTpaAcceptModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/AutoTpaAcceptModule.java`
- [x] `NoDelayModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/NoDelayModule.java`
- [x] `NoFallModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/NoFallModule.java`
- [x] `BlockESPModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/BlockESPModule.java`
- [x] `BowSpammerModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/BowSpammerModule.java`
- [x] `Box` — `src/main/java/klodovka/klaifmvp/module/impl/visual/BlockESPModule.java`
- [x] `DragonFlyModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/DragonFlyModule.java`
- [x] `MineHelperModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/MineHelperModule.java`
- [x] `ShieldBlockerModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/ShieldBlockerModule.java`
- [x] `TrashDropState` — `src/main/java/klodovka/klaifmvp/module/impl/pve/MineHelperModule.java`
- [x] `WaterBoostModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/WaterBoostModule.java`
- [x] `ChickenGunModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ChickenGunModule.java`
- [x] `CrystalChamsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/CrystalChamsModule.java`
- [x] `InvseeExploitModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/InvseeExploitModule.java`
- [x] `SpeedModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/SpeedModule.java`
- [x] `AutoGappleModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AutoGappleModule.java`
- [x] `GuiMoveModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/GuiMoveModule.java`
- [x] `NoSlowModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/NoSlowModule.java`
- [x] `PveManagerModule` — `src/main/java/klodovka/klaifmvp/module/impl/pve/PveManagerModule.java`
- [x] `SpheresModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/SpheresModule.java`
- [x] `SwingAnimationModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/SwingAnimationModule.java`
- [x] `TimerModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/TimerModule.java`
- [x] `AntiBotModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AntiBotModule.java`

## Batch 70 — `klodovka.klaifmvp.module.impl` (30 classes)

- [x] `AntiThornsModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AntiThornsModule.java`
- [x] `AutoExplosionModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/AutoExplosionModule.java`
- [x] `AutoJumpModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/AutoJumpModule.java`
- [x] `BetterTabModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/BetterTabModule.java`
- [x] `BlockOutlineModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/BlockOutlineModule.java`
- [x] `ChamsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/ChamsModule.java`
- [x] `ChestStealerModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ChestStealerModule.java`
- [x] `ClickGUIModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/ClickGUIModule.java`
- [x] `DeathCoordsModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/DeathCoordsModule.java`
- [x] `DeathPoint` — `src/main/java/klodovka/klaifmvp/module/impl/movement/TpBackModule.java`
- [x] `ElytraMotionModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/ElytraMotionModule.java`
- [x] `ItemPhysicsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/ItemPhysicsModule.java`
- [x] `LyricsWorldModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/LyricsWorldModule.java`
- [x] `M9BayonetModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/M9BayonetModule.java`
- [x] `MotionBlurModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/MotionBlurModule.java`
- [x] `NameProtectModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/NameProtectModule.java`
- [x] `NoEntityTraceModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/NoEntityTraceModule.java`
- [x] `NoFriendDamageModule` — `src/main/java/klodovka/klaifmvp/module/impl/combat/NoFriendDamageModule.java`
- [x] `NoPushModule` — `src/main/java/klodovka/klaifmvp/module/impl/player/NoPushModule.java`
- [x] `OptimizationModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/OptimizationModule.java`
- [x] `OptionsSnapshot` — `src/main/java/klodovka/klaifmvp/module/impl/misc/OptimizationModule.java`
- [x] `ParkourModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/ParkourModule.java`
- [x] `RemovalsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/RemovalsModule.java`
- [x] `ShaderHandsModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/ShaderHandsModule.java`
- [x] `SmoothCameraModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/SmoothCameraModule.java`
- [x] `SprintModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/SprintModule.java`
- [x] `TargetESPModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/TargetESPModule.java`
- [x] `TestModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/TestModule.java`
- [x] `TpBackModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/TpBackModule.java`
- [x] `UnhookClientModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/UnhookClientModule.java`

## Batch 71 — `klodovka.klaifmvp.module.impl` (4 classes)

- [x] `ViewModelModule` — `src/main/java/klodovka/klaifmvp/module/impl/visual/ViewModelModule.java`
- [x] `WallClimbModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/WallClimbModule.java`
- [x] `WaterSpeedModule` — `src/main/java/klodovka/klaifmvp/module/impl/movement/WaterSpeedModule.java`
- [x] `XCarryModule` — `src/main/java/klodovka/klaifmvp/module/impl/misc/XCarryModule.java`

## Batch 72 — `klodovka.klaifmvp.movement` (9 classes)

- [x] `PlayerMovementSimulator` — `src/main/java/klodovka/klaifmvp/movement/PlayerMovementSimulator.java`
- [x] `SimState` — `src/main/java/klodovka/klaifmvp/movement/PlayerMovementSimulator.java`
- [x] `WebBreaker` — `src/main/java/klodovka/klaifmvp/movement/WebBreaker.java`
- [x] `WebState` — `src/main/java/klodovka/klaifmvp/movement/WebBreaker.java`
- [x] `ObstaclePhase` — `src/main/java/klodovka/klaifmvp/movement/ObstaclePhase.java`
- [x] `GlideCorrection` — `src/main/java/klodovka/klaifmvp/movement/GlideCorrection.java`
- [x] `JumpDelay` — `src/main/java/klodovka/klaifmvp/movement/JumpDelay.java`
- [x] `NoClipState` — `src/main/java/klodovka/klaifmvp/movement/NoClipState.java`
- [x] `LavaSafety` — `src/main/java/klodovka/klaifmvp/movement/LavaSafety.java`

## Batch 73 — `klodovka.klaifmvp.music` (18 classes)

- [x] `Cached` — `src/main/java/klodovka/klaifmvp/music/SpotifyLyricsClient.java`
- [x] `Playback` — `src/main/java/klodovka/klaifmvp/music/SpotifyLyricsClient.java`
- [x] `SpotifyLyricsClient` — `src/main/java/klodovka/klaifmvp/music/SpotifyLyricsClient.java`
- [x] `Line` — `src/main/java/klodovka/klaifmvp/music/TimedLyrics.java`
- [x] `TimedLyrics` — `src/main/java/klodovka/klaifmvp/music/TimedLyrics.java`
- [x] `Word` — `src/main/java/klodovka/klaifmvp/music/TimedLyrics.java`
- [x] `Image` — `src/main/java/klodovka/klaifmvp/music/LyricsImage.java`
- [x] `LyricsImage` — `src/main/java/klodovka/klaifmvp/music/LyricsImage.java`
- [x] `ExtrudedLyricsGeometry` — `src/main/java/klodovka/klaifmvp/music/ExtrudedLyricsGeometry.java`
- [x] `TrackMatcher` — `src/main/java/klodovka/klaifmvp/music/TrackMatcher.java`
- [x] `CurrentLyricsPhrase` — `src/main/java/klodovka/klaifmvp/music/CurrentLyricsPhrase.java`
- [x] `LyricsWordPose` — `src/main/java/klodovka/klaifmvp/music/LyricsWordPose.java`
- [x] `Pose` — `src/main/java/klodovka/klaifmvp/music/LyricsWordPose.java`
- [x] `ArtworkImageNormalizer` — `src/main/java/klodovka/klaifmvp/music/ArtworkImageNormalizer.java`
- [x] `LyricsPhrases` — `src/main/java/klodovka/klaifmvp/music/LyricsPhrases.java`
- [x] `Phrase` — `src/main/java/klodovka/klaifmvp/music/LyricsPhrases.java`
- [x] `DeezerArtworkClient` — `src/main/java/klodovka/klaifmvp/music/DeezerArtworkClient.java`
- [x] `TrackIdentity` — `src/main/java/klodovka/klaifmvp/music/TrackIdentity.java`

## Batch 74 — `klodovka.klaifmvp.network.presence` (2 classes)

- [x] `DancePresenceClient` — `src/main/java/klodovka/klaifmvp/network/presence/DancePresenceClient.java`
- [x] `RemoteDance` — `src/main/java/klodovka/klaifmvp/network/presence/DancePresenceClient.java`

## Batch 75 — `klodovka.klaifmvp.neuro` (5 classes)

- [x] `RotationSampler` — `src/main/java/klodovka/klaifmvp/neuro/RotationSampler.java`
- [x] `RotationDatasetRecorder` — `src/main/java/klodovka/klaifmvp/neuro/RotationDatasetRecorder.java`
- [x] `RotationNetwork` — `src/main/java/klodovka/klaifmvp/neuro/RotationNetwork.java`
- [x] `NeuroTrainer` — `src/main/java/klodovka/klaifmvp/neuro/NeuroTrainer.java`
- [x] `NeuroModels` — `src/main/java/klodovka/klaifmvp/neuro/NeuroModels.java`

## Batch 76 — `klodovka.klaifmvp.optimization` (30 classes)

- [x] `Cube` — `src/main/java/klodovka/klaifmvp/optimization/ModelVertexStream.java`
- [x] `Flat` — `src/main/java/klodovka/klaifmvp/optimization/ModelVertexStream.java`
- [x] `Job` — `src/main/java/klodovka/klaifmvp/optimization/ModelVertexStream.java`
- [x] `ModelVertexStream` — `src/main/java/klodovka/klaifmvp/optimization/ModelVertexStream.java`
- [x] `ParallelParticles` — `src/main/java/klodovka/klaifmvp/optimization/ParallelParticles.java`
- [x] `Capture` — `src/main/java/klodovka/klaifmvp/optimization/EntityAnimationCache.java`
- [x] `EntityAnimationCache` — `src/main/java/klodovka/klaifmvp/optimization/EntityAnimationCache.java`
- [x] `Holder` — `src/main/java/klodovka/klaifmvp/optimization/EntityAnimationCache.java`
- [x] `Call` — `src/main/java/klodovka/klaifmvp/optimization/ModelSubmitCache.java`
- [x] `ModelSubmitCache` — `src/main/java/klodovka/klaifmvp/optimization/ModelSubmitCache.java`
- [x] `Recording` — `src/main/java/klodovka/klaifmvp/optimization/ModelSubmitCache.java`
- [x] `Job` — `src/main/java/klodovka/klaifmvp/optimization/RenderWorkerPool.java`
- [x] `RenderWorkerPool` — `src/main/java/klodovka/klaifmvp/optimization/RenderWorkerPool.java`
- [x] `Stream` — `src/main/java/klodovka/klaifmvp/optimization/RenderWorkerPool.java`
- [x] `ParticleTickBudget` — `src/main/java/klodovka/klaifmvp/optimization/ParticleTickBudget.java`
- [x] `GlStateShortcuts` — `src/main/java/klodovka/klaifmvp/optimization/GlStateShortcuts.java`
- [x] `SkinAtlas` — `src/main/java/klodovka/klaifmvp/optimization/SkinAtlas.java`
- [x] `Slot` — `src/main/java/klodovka/klaifmvp/optimization/SkinAtlas.java`
- [x] `Sprite` — `src/main/java/klodovka/klaifmvp/optimization/SkinAtlas.java`
- [x] `Texture` — `src/main/java/klodovka/klaifmvp/optimization/SkinAtlas.java`
- [x] `Key` — `src/main/java/klodovka/klaifmvp/optimization/PreparedTextCache.java`
- [x] `PreparedTextCache` — `src/main/java/klodovka/klaifmvp/optimization/PreparedTextCache.java`
- [x] `FastDepthClear` — `src/main/java/klodovka/klaifmvp/optimization/FastDepthClear.java`
- [x] `TextureBufferBindings` — `src/main/java/klodovka/klaifmvp/optimization/TextureBufferBindings.java`
- [x] `Flat` — `src/main/java/klodovka/klaifmvp/optimization/FlatItemGeometry.java`
- [x] `FlatItemGeometry` — `src/main/java/klodovka/klaifmvp/optimization/FlatItemGeometry.java`
- [x] `HudCacheThreshold` — `src/main/java/klodovka/klaifmvp/optimization/HudCacheThreshold.java`
- [x] `FastGpuTextures` — `src/main/java/klodovka/klaifmvp/optimization/FastGpuTextures.java`
- [x] `FrameInterval` — `src/main/java/klodovka/klaifmvp/optimization/FrameInterval.java`
- [x] `RenderDistanceLod` — `src/main/java/klodovka/klaifmvp/optimization/RenderDistanceLod.java`

## Batch 77 — `klodovka.klaifmvp.optimization` (22 classes)

- [x] `SodiumVertexBridge` — `src/main/java/klodovka/klaifmvp/optimization/SodiumVertexBridge.java`
- [x] `HudRenderCache` — `src/main/java/klodovka/klaifmvp/optimization/HudRenderCache.java`
- [x] `RenderLightCache` — `src/main/java/klodovka/klaifmvp/optimization/RenderLightCache.java`
- [x] `SodiumVertexWriter` — `src/main/java/klodovka/klaifmvp/optimization/SodiumVertexWriter.java`
- [x] `Shared` — `src/main/java/klodovka/klaifmvp/optimization/SharedFrameFence.java`
- [x] `SharedFrameFence` — `src/main/java/klodovka/klaifmvp/optimization/SharedFrameFence.java`
- [x] `BoundedMap` — `src/main/java/klodovka/klaifmvp/optimization/BoundedMap.java`
- [x] `Entry` — `src/main/java/klodovka/klaifmvp/optimization/ItemBoundsCache.java`
- [x] `FrameActivation` — `src/main/java/klodovka/klaifmvp/optimization/FrameActivation.java`
- [x] `FrameFenceFactory` — `src/main/java/klodovka/klaifmvp/optimization/FrameFenceFactory.java`
- [x] `GuiItemRefreshPolicy` — `src/main/java/klodovka/klaifmvp/optimization/GuiItemRefreshPolicy.java`
- [x] `HudExtraction` — `src/main/java/klodovka/klaifmvp/optimization/HudExtraction.java`
- [x] `IrisState` — `src/main/java/klodovka/klaifmvp/optimization/IrisState.java`
- [x] `ItemBoundsCache` — `src/main/java/klodovka/klaifmvp/optimization/ItemBoundsCache.java`
- [x] `OptimizationOptions` — `src/main/java/klodovka/klaifmvp/optimization/OptimizationOptions.java`
- [x] `PackedModelVertexFormat` — `src/main/java/klodovka/klaifmvp/optimization/PackedModelVertexFormat.java`
- [x] `ParallelModelCollector` — `src/main/java/klodovka/klaifmvp/optimization/ParallelModelCollector.java`
- [x] `RenderThreadStack` — `src/main/java/klodovka/klaifmvp/optimization/RenderThreadStack.java`
- [x] `StableFormattedText` — `src/main/java/klodovka/klaifmvp/optimization/StableFormattedText.java`
- [x] `StyledTextSegment` — `src/main/java/klodovka/klaifmvp/optimization/StyledTextSegment.java`
- [x] `ThreadStack` — `src/main/java/klodovka/klaifmvp/optimization/RenderThreadStack.java`
- [x] `VertexOffsets` — `src/main/java/klodovka/klaifmvp/optimization/VertexOffsets.java`

## Batch 78 — `klodovka.klaifmvp.party` (6 classes)

- [x] `PartyClient` — `src/main/java/klodovka/klaifmvp/party/PartyClient.java`
- [x] `ThrowingRunnable` — `src/main/java/klodovka/klaifmvp/party/PartyClient.java`
- [x] `PartyMarkerRenderer` — `src/main/java/klodovka/klaifmvp/party/PartyMarkerRenderer.java`
- [x] `PartyHttp` — `src/main/java/klodovka/klaifmvp/party/PartyHttp.java`
- [x] `PartyConfig` — `src/main/java/klodovka/klaifmvp/party/PartyConfig.java`
- [x] `PartyMember` — `src/main/java/klodovka/klaifmvp/party/PartyMember.java`

## Batch 79 — `klodovka.klaifmvp.prank` (7 classes)

- [x] `BugPrankRenderer` — `src/main/java/klodovka/klaifmvp/prank/BugPrankRenderer.java`
- [x] `PrankController` — `src/main/java/klodovka/klaifmvp/prank/PrankController.java`
- [x] `Receipt` — `src/main/java/klodovka/klaifmvp/prank/PrankController.java`
- [x] `PrankOverlay` — `src/main/java/klodovka/klaifmvp/prank/PrankOverlay.java`
- [x] `Bug` — `src/main/java/klodovka/klaifmvp/prank/BugPrankAnimation.java`
- [x] `BugPrankAnimation` — `src/main/java/klodovka/klaifmvp/prank/BugPrankAnimation.java`
- [x] `PrankVisibility` — `src/main/java/klodovka/klaifmvp/prank/PrankVisibility.java`

## Batch 80 — `klodovka.klaifmvp.profile` (2 classes)

- [x] `UserProfile` — `src/main/java/klodovka/klaifmvp/profile/UserProfile.java`
- [x] `DevelopmentProfile` — `src/main/java/klodovka/klaifmvp/profile/DevelopmentProfile.java`

## Batch 81 — `klodovka.klaifmvp.render` (30 classes)

- [x] `ShaderSourceLoader` — `src/main/java/klodovka/klaifmvp/render/ShaderSourceLoader.java`
- [x] `ScreenBounds` — `src/main/java/klodovka/klaifmvp/render/WorldProjection.java`
- [x] `ScreenPoint` — `src/main/java/klodovka/klaifmvp/render/WorldProjection.java`
- [x] `WorldProjection` — `src/main/java/klodovka/klaifmvp/render/WorldProjection.java`
- [x] `VisibilityVolumes` — `src/main/java/klodovka/klaifmvp/render/VisibilityVolumes.java`
- [x] `Volume` — `src/main/java/klodovka/klaifmvp/render/VisibilityVolumes.java`
- [x] `FlashTrack` — `src/main/java/klodovka/klaifmvp/render/HurtFlashColors.java`
- [x] `HurtFlashColors` — `src/main/java/klodovka/klaifmvp/render/HurtFlashColors.java`
- [x] `GlowIconRenderer` — `src/main/java/klodovka/klaifmvp/render/GlowIconRenderer.java`
- [x] `WindowIcon` — `src/main/java/klodovka/klaifmvp/render/WindowIcon.java`
- [x] `AccentColors` — `src/main/java/klodovka/klaifmvp/render/AccentColors.java`
- [x] `Colors` — `src/main/java/klodovka/klaifmvp/render/AccentColors.java`
- [x] `Sizes` — `src/main/java/klodovka/klaifmvp/render/AccentColors.java`
- [x] `ResizableRenderTarget` — `src/main/java/klodovka/klaifmvp/render/ResizableRenderTarget.java`
- [x] `RenderPipelineRegistry` — `src/main/java/klodovka/klaifmvp/render/RenderPipelineRegistry.java`
- [x] `Header` — `src/main/java/klodovka/klaifmvp/render/TextureRegistry.java`
- [x] `Hud` — `src/main/java/klodovka/klaifmvp/render/TextureRegistry.java`
- [x] `Icons` — `src/main/java/klodovka/klaifmvp/render/TextureRegistry.java`
- [x] `JackHeadRenderItem` — `src/main/java/klodovka/klaifmvp/render/JackHeadRenderItem.java`
- [x] `Logos` — `src/main/java/klodovka/klaifmvp/render/TextureRegistry.java`
- [x] `Shader` — `src/main/java/klodovka/klaifmvp/render/TextureRegistry.java`
- [x] `TextureRegistry` — `src/main/java/klodovka/klaifmvp/render/TextureRegistry.java`
- [x] `OpenGlCompatibility` — `src/main/java/klodovka/klaifmvp/render/OpenGlCompatibility.java`
- [x] `EmbeddedShaderSources` — `src/main/java/klodovka/klaifmvp/render/EmbeddedShaderSources.java`
- [x] `MeshBuffer` — `src/main/java/klodovka/klaifmvp/render/MeshBuffer.java`
- [x] `CameraPosition` — `src/main/java/klodovka/klaifmvp/render/CameraPosition.java`
- [x] `EntityRenderFrame` — `src/main/java/klodovka/klaifmvp/render/EntityRenderFrame.java`
- [x] `EntityRenderGeometry` — `src/main/java/klodovka/klaifmvp/render/EntityRenderGeometry.java`
- [x] `HudBounds` — `src/main/java/klodovka/klaifmvp/render/HudBounds.java`
- [x] `RenderContext` — `src/main/java/klodovka/klaifmvp/render/RenderContext.java`

## Batch 82 — `klodovka.klaifmvp.render` (2 classes)

- [x] `State2D` — `src/main/java/klodovka/klaifmvp/render/RenderContext.java`
- [x] `State3D` — `src/main/java/klodovka/klaifmvp/render/RenderContext.java`

## Batch 83 — `klodovka.klaifmvp.render.chams` (11 classes)

- [x] `ChamsComposite` — `src/main/java/klodovka/klaifmvp/render/chams/ChamsComposite.java`
- [x] `EntityMaskRenderer` — `src/main/java/klodovka/klaifmvp/render/chams/EntityMaskRenderer.java`
- [x] `MaskFrame` — `src/main/java/klodovka/klaifmvp/render/chams/EntityMaskRenderer.java`
- [x] `CrystalChamsRenderer` — `src/main/java/klodovka/klaifmvp/render/chams/CrystalChamsRenderer.java`
- [x] `PopChamsRenderer` — `src/main/java/klodovka/klaifmvp/render/chams/PopChamsRenderer.java`
- [x] `ChamsTargetSelector` — `src/main/java/klodovka/klaifmvp/render/chams/ChamsTargetSelector.java`
- [x] `PopChamsComposite` — `src/main/java/klodovka/klaifmvp/render/chams/PopChamsComposite.java`
- [x] `ChamsRenderTypes` — `src/main/java/klodovka/klaifmvp/render/chams/ChamsRenderTypes.java`
- [x] `Key` — `src/main/java/klodovka/klaifmvp/render/chams/ChamsRenderTypes.java`
- [x] `Kind` — `src/main/java/klodovka/klaifmvp/render/chams/ChamsRenderTypes.java`
- [x] `ChamsRenderer` — `src/main/java/klodovka/klaifmvp/render/chams/ChamsRenderer.java`

## Batch 84 — `klodovka.klaifmvp.render.font` (21 classes)

- [x] `Atlas` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `Bounds` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `FontFile` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `Glyph` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `KerningPair` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `Line` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `Metrics` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `Paragraph` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `RawBounds` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `RawGlyph` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `SdfFont` — `src/main/java/klodovka/klaifmvp/render/font/SdfFont.java`
- [x] `Run` — `src/main/java/klodovka/klaifmvp/render/font/StyledTextLayout.java`
- [x] `StyledTextLayout` — `src/main/java/klodovka/klaifmvp/render/font/StyledTextLayout.java`
- [x] `SdfTextRenderer` — `src/main/java/klodovka/klaifmvp/render/font/SdfTextRenderer.java`
- [x] `Fonts` — `src/main/java/klodovka/klaifmvp/render/font/Fonts.java`
- [x] `Holder` — `src/main/java/klodovka/klaifmvp/render/font/Fonts.java`
- [x] `Builder` — `src/main/java/klodovka/klaifmvp/render/font/FontFamily.java`
- [x] `FontFamily` — `src/main/java/klodovka/klaifmvp/render/font/FontFamily.java`
- [x] `TrueTypeGlyphBitmap` — `src/main/java/klodovka/klaifmvp/render/font/TrueTypeGlyphBitmap.java`
- [x] `FontWeight` — `src/main/java/klodovka/klaifmvp/render/font/FontWeight.java`
- [x] `IconFonts` — `src/main/java/klodovka/klaifmvp/render/font/IconFonts.java`

## Batch 85 — `klodovka.klaifmvp.render.gui` (30 classes)

- [x] `ColorGridBuilder` — `src/main/java/klodovka/klaifmvp/render/gui/GuiRenderer.java`
- [x] `FrameState` — `src/main/java/klodovka/klaifmvp/render/gui/GuiRenderer.java`
- [x] `GuiRenderer` — `src/main/java/klodovka/klaifmvp/render/gui/GuiRenderer.java`
- [x] `RectBuilder` — `src/main/java/klodovka/klaifmvp/render/gui/GuiRenderer.java`
- [x] `TextBuilder` — `src/main/java/klodovka/klaifmvp/render/gui/GuiRenderer.java`
- [x] `TextureBuilder` — `src/main/java/klodovka/klaifmvp/render/gui/GuiRenderer.java`
- [x] `RoundedRectState` — `src/main/java/klodovka/klaifmvp/render/gui/RoundedRectState.java`
- [x] `TextRenderState` — `src/main/java/klodovka/klaifmvp/render/gui/TextRenderState.java`
- [x] `BorderRenderer` — `src/main/java/klodovka/klaifmvp/render/gui/BorderRenderer.java`
- [x] `ColorGridState` — `src/main/java/klodovka/klaifmvp/render/gui/ColorGridState.java`
- [x] `ColorGridTexture` — `src/main/java/klodovka/klaifmvp/render/gui/ColorGridState.java`
- [x] `Key` — `src/main/java/klodovka/klaifmvp/render/gui/ColorGridState.java`
- [x] `GuiRenderState` — `src/main/java/klodovka/klaifmvp/render/gui/GuiRenderState.java`
- [x] `ProgressRingState` — `src/main/java/klodovka/klaifmvp/render/gui/ProgressRingState.java`
- [x] `RoundedTextureState` — `src/main/java/klodovka/klaifmvp/render/gui/RoundedTextureState.java`
- [x] `ManagedTexture` — `src/main/java/klodovka/klaifmvp/render/gui/ManagedTexture.java`
- [x] `TextureRenderState` — `src/main/java/klodovka/klaifmvp/render/gui/TextureRenderState.java`
- [x] `ColorPickerState` — `src/main/java/klodovka/klaifmvp/render/gui/ColorPickerState.java`
- [x] `MenuBackgroundState` — `src/main/java/klodovka/klaifmvp/render/gui/MenuBackgroundState.java`
- [x] `PackedGuiAttributes` — `src/main/java/klodovka/klaifmvp/render/gui/PackedGuiAttributes.java`
- [x] `Point` — `src/main/java/klodovka/klaifmvp/render/gui/RoundedRectPath.java`
- [x] `RoundedRectPath` — `src/main/java/klodovka/klaifmvp/render/gui/RoundedRectPath.java`
- [x] `BackdropBlur` — `src/main/java/klodovka/klaifmvp/render/gui/BackdropBlur.java`
- [x] `QuadGuiState` — `src/main/java/klodovka/klaifmvp/render/gui/QuadGuiState.java`
- [x] `GuiScale` — `src/main/java/klodovka/klaifmvp/render/gui/GuiScale.java`
- [x] `GuiPipelines` — `src/main/java/klodovka/klaifmvp/render/gui/GuiPipelines.java`
- [x] `GuiScaleOverride` — `src/main/java/klodovka/klaifmvp/render/gui/GuiScaleOverride.java`
- [x] `CompositeGuiState` — `src/main/java/klodovka/klaifmvp/render/gui/CompositeGuiState.java`
- [x] `GuiPipelineCatalog` — `src/main/java/klodovka/klaifmvp/render/gui/GuiPipelineCatalog.java`
- [x] `GuiVertexFormats` — `src/main/java/klodovka/klaifmvp/render/gui/GuiVertexFormats.java`

## Batch 86 — `klodovka.klaifmvp.render.gui` (3 classes)

- [x] `PlayerHeadRenderer` — `src/main/java/klodovka/klaifmvp/render/gui/PlayerHeadRenderer.java`
- [x] `ProfileAvatarRenderer` — `src/main/java/klodovka/klaifmvp/render/gui/ProfileAvatarRenderer.java`
- [x] `TextAlignment` — `src/main/java/klodovka/klaifmvp/render/gui/TextAlignment.java`

## Batch 87 — `klodovka.klaifmvp.render.hands` (13 classes)

- [x] `BayonetRenderer` — `src/main/java/klodovka/klaifmvp/render/hands/BayonetRenderer.java`
- [x] `ArmEffectsRenderer` — `src/main/java/klodovka/klaifmvp/render/hands/ArmEffectsRenderer.java`
- [x] `BayonetAnimation` — `src/main/java/klodovka/klaifmvp/render/hands/BayonetAnimation.java`
- [x] `Bone` — `src/main/java/klodovka/klaifmvp/render/hands/BayonetAnimation.java`
- [x] `Clip` — `src/main/java/klodovka/klaifmvp/render/hands/BayonetAnimation.java`
- [x] `Pose` — `src/main/java/klodovka/klaifmvp/render/hands/BayonetAnimation.java`
- [x] `ShaderHandsRenderer` — `src/main/java/klodovka/klaifmvp/render/hands/ShaderHandsRenderer.java`
- [x] `BayonetMesh` — `src/main/java/klodovka/klaifmvp/render/hands/BayonetMesh.java`
- [x] `Mesh` — `src/main/java/klodovka/klaifmvp/render/hands/BayonetMesh.java`
- [x] `HandHistoryBuffer` — `src/main/java/klodovka/klaifmvp/render/hands/HandHistoryBuffer.java`
- [x] `HoldMyItemsPack` — `src/main/java/klodovka/klaifmvp/render/hands/HoldMyItemsPack.java`
- [x] `BayonetRenderType` — `src/main/java/klodovka/klaifmvp/render/hands/BayonetRenderType.java`
- [x] `HoldMyItemsCompatibility` — `src/main/java/klodovka/klaifmvp/render/hands/HoldMyItemsCompatibility.java`

## Batch 88 — `klodovka.klaifmvp.render.music` (4 classes)

- [x] `FloatingWord` — `src/main/java/klodovka/klaifmvp/render/music/LyricsWorldRenderer.java`
- [x] `Fragment` — `src/main/java/klodovka/klaifmvp/render/music/LyricsWorldRenderer.java`
- [x] `LyricsWorldRenderer` — `src/main/java/klodovka/klaifmvp/render/music/LyricsWorldRenderer.java`
- [x] `LyricsMesh` — `src/main/java/klodovka/klaifmvp/render/music/LyricsMesh.java`

## Batch 89 — `klodovka.klaifmvp.render.nametag` (5 classes)

- [x] `Entry` — `src/main/java/klodovka/klaifmvp/render/nametag/NameTagDetails.java`
- [x] `Gear` — `src/main/java/klodovka/klaifmvp/render/nametag/NameTagDetails.java`
- [x] `HandName` — `src/main/java/klodovka/klaifmvp/render/nametag/NameTagDetails.java`
- [x] `Line` — `src/main/java/klodovka/klaifmvp/render/nametag/NameTagDetails.java`
- [x] `NameTagDetails` — `src/main/java/klodovka/klaifmvp/render/nametag/NameTagDetails.java`

## Batch 90 — `klodovka.klaifmvp.render.post` (6 classes)

- [x] `KawaseBlur` — `src/main/java/klodovka/klaifmvp/render/post/KawaseBlur.java`
- [x] `UniformWriter` — `src/main/java/klodovka/klaifmvp/render/post/KawaseBlur.java`
- [x] `MotionBlurRenderer` — `src/main/java/klodovka/klaifmvp/render/post/MotionBlurRenderer.java`
- [x] `WorldPipelines` — `src/main/java/klodovka/klaifmvp/render/post/WorldPipelines.java`
- [x] `PostProcessing` — `src/main/java/klodovka/klaifmvp/render/post/PostProcessing.java`
- [x] `WorldSaturationRenderer` — `src/main/java/klodovka/klaifmvp/render/post/WorldSaturationRenderer.java`

## Batch 91 — `klodovka.klaifmvp.render.target` (30 classes)

- [x] `Bolt` — `src/main/java/klodovka/klaifmvp/render/target/TargetLightningEffect.java`
- [x] `Shock` — `src/main/java/klodovka/klaifmvp/render/target/TargetLightningEffect.java`
- [x] `TargetLightningEffect` — `src/main/java/klodovka/klaifmvp/render/target/TargetLightningEffect.java`
- [x] `TargetEspRenderer` — `src/main/java/klodovka/klaifmvp/render/target/TargetEspRenderer.java`
- [x] `Spark` — `src/main/java/klodovka/klaifmvp/render/target/TargetGhostEffect.java`
- [x] `TargetGhostEffect` — `src/main/java/klodovka/klaifmvp/render/target/TargetGhostEffect.java`
- [x] `Ember` — `src/main/java/klodovka/klaifmvp/render/target/TargetSoulEffect.java`
- [x] `TargetSoulEffect` — `src/main/java/klodovka/klaifmvp/render/target/TargetSoulEffect.java`
- [x] `TargetCircleRenderer` — `src/main/java/klodovka/klaifmvp/render/target/TargetCircleRenderer.java`
- [x] `TargetPentagramRenderer` — `src/main/java/klodovka/klaifmvp/render/target/TargetPentagramRenderer.java`
- [x] `Fragment` — `src/main/java/klodovka/klaifmvp/render/target/TargetDeathFragments.java`
- [x] `TargetDeathFragments` — `src/main/java/klodovka/klaifmvp/render/target/TargetDeathFragments.java`
- [x] `TargetMeshRenderer` — `src/main/java/klodovka/klaifmvp/render/target/TargetMeshRenderer.java`
- [x] `DonorGeometryMath` — `src/main/java/klodovka/klaifmvp/render/target/DonorGeometryMath.java`
- [x] `TargetSpiralRenderer` — `src/main/java/klodovka/klaifmvp/render/target/TargetSpiralRenderer.java`
- [x] `TargetLighting` — `src/main/java/klodovka/klaifmvp/render/target/TargetLighting.java`
- [x] `TargetBloomRenderer` — `src/main/java/klodovka/klaifmvp/render/target/TargetBloomRenderer.java`
- [x] `SecondaryGhostEffect` — `src/main/java/klodovka/klaifmvp/render/target/SecondaryGhostEffect.java`
- [x] `TargetEffectRenderer` — `src/main/java/klodovka/klaifmvp/render/target/TargetEffectRenderer.java`
- [x] `AuraMarkerRenderer` — `src/main/java/klodovka/klaifmvp/render/target/AuraMarkerRenderer.java`
- [x] `MarkerGeometry` — `src/main/java/klodovka/klaifmvp/render/target/AuraMarkerRenderer.java`
- [x] `DonorCrystalEffect` — `src/main/java/klodovka/klaifmvp/render/target/DonorCrystalEffect.java`
- [x] `FragmentAnimation` — `src/main/java/klodovka/klaifmvp/render/target/FragmentAnimation.java`
- [x] `TargetOcclusionGrid` — `src/main/java/klodovka/klaifmvp/render/target/TargetOcclusionGrid.java`
- [x] `GhostOrbitEffect` — `src/main/java/klodovka/klaifmvp/render/target/GhostOrbitEffect.java`
- [x] `ScanPhaseAnimation` — `src/main/java/klodovka/klaifmvp/render/target/ScanPhaseAnimation.java`
- [x] `TargetScanRenderer` — `src/main/java/klodovka/klaifmvp/render/target/TargetScanRenderer.java`
- [x] `DonorCrystalGeometry` — `src/main/java/klodovka/klaifmvp/render/target/DonorCrystalGeometry.java`
- [x] `DonorCrystalAnimation` — `src/main/java/klodovka/klaifmvp/render/target/DonorCrystalAnimation.java`
- [x] `ColoredPointSink` — `src/main/java/klodovka/klaifmvp/render/target/ColoredPointSink.java`

## Batch 92 — `klodovka.klaifmvp.render.target` (4 classes)

- [x] `GeometryVertexSink` — `src/main/java/klodovka/klaifmvp/render/target/GeometryVertexSink.java`
- [x] `ModelPointSink` — `src/main/java/klodovka/klaifmvp/render/target/ModelPointSink.java`
- [x] `TargetValueTween` — `src/main/java/klodovka/klaifmvp/render/target/TargetValueTween.java`
- [x] `TexturedPointSink` — `src/main/java/klodovka/klaifmvp/render/target/TexturedPointSink.java`

## Batch 93 — `klodovka.klaifmvp.render.world` (30 classes)

- [x] `Sprite` — `src/main/java/klodovka/klaifmvp/render/world/WorldSpriteRenderer.java`
- [x] `WorldSpriteRenderer` — `src/main/java/klodovka/klaifmvp/render/world/WorldSpriteRenderer.java`
- [x] `AtmosphereRenderer` — `src/main/java/klodovka/klaifmvp/render/world/AtmosphereRenderer.java`
- [x] `Particle` — `src/main/java/klodovka/klaifmvp/render/world/ParticleSystem.java`
- [x] `ParticleSystem` — `src/main/java/klodovka/klaifmvp/render/world/ParticleSystem.java`
- [x] `Source` — `src/main/java/klodovka/klaifmvp/render/world/ParticleSystem.java`
- [x] `AmbienceRenderer` — `src/main/java/klodovka/klaifmvp/render/world/AmbienceRenderer.java`
- [x] `GhostTrailRenderer` — `src/main/java/klodovka/klaifmvp/render/world/GhostTrailRenderer.java`
- [x] `BlockOutlineRenderer` — `src/main/java/klodovka/klaifmvp/render/world/BlockOutlineRenderer.java`
- [x] `SakuraPetalRenderer` — `src/main/java/klodovka/klaifmvp/render/world/SakuraPetalRenderer.java`
- [x] `SphereTrailRenderer` — `src/main/java/klodovka/klaifmvp/render/world/SphereTrailRenderer.java`
- [x] `RainLoop` — `src/main/java/klodovka/klaifmvp/render/world/StormWeather.java`
- [x] `StormWeather` — `src/main/java/klodovka/klaifmvp/render/world/StormWeather.java`
- [x] `CapturingConsumer` — `src/main/java/klodovka/klaifmvp/render/world/EntityMeshCapture.java`
- [x] `EntityMeshCapture` — `src/main/java/klodovka/klaifmvp/render/world/EntityMeshCapture.java`
- [x] `BuiltMesh` — `src/main/java/klodovka/klaifmvp/render/world/WorldMeshRenderer.java`
- [x] `Line` — `src/main/java/klodovka/klaifmvp/render/world/WorldMeshRenderer.java`
- [x] `PlaneRect` — `src/main/java/klodovka/klaifmvp/render/world/WorldMeshRenderer.java`
- [x] `Ring` — `src/main/java/klodovka/klaifmvp/render/world/WorldMeshRenderer.java`
- [x] `WorldMesh` — `src/main/java/klodovka/klaifmvp/render/world/WorldMeshRenderer.java`
- [x] `WorldMeshRenderer` — `src/main/java/klodovka/klaifmvp/render/world/WorldMeshRenderer.java`
- [x] `OrbitTrailHistory` — `src/main/java/klodovka/klaifmvp/render/world/OrbitTrailHistory.java`
- [x] `Path` — `src/main/java/klodovka/klaifmvp/render/world/TrajectoryRenderer.java`
- [x] `Ring` — `src/main/java/klodovka/klaifmvp/render/world/TrajectoryRenderer.java`
- [x] `TrajectoryRenderer` — `src/main/java/klodovka/klaifmvp/render/world/TrajectoryRenderer.java`
- [x] `ProceduralParticle` — `src/main/java/klodovka/klaifmvp/render/world/ProceduralParticle.java`
- [x] `Collider` — `src/main/java/klodovka/klaifmvp/render/world/HitEffectParticles.java`
- [x] `Contact` — `src/main/java/klodovka/klaifmvp/render/world/HitEffectParticles.java`
- [x] `HitEffectParticles` — `src/main/java/klodovka/klaifmvp/render/world/HitEffectParticles.java`
- [x] `Kind` — `src/main/java/klodovka/klaifmvp/render/world/HitEffectParticles.java`

## Batch 94 — `klodovka.klaifmvp.render.world` (30 classes)

- [x] `Particle` — `src/main/java/klodovka/klaifmvp/render/world/HitEffectParticles.java`
- [x] `Style` — `src/main/java/klodovka/klaifmvp/render/world/HitEffectParticles.java`
- [x] `SphereTrailHistory` — `src/main/java/klodovka/klaifmvp/render/world/SphereTrailHistory.java`
- [x] `JumpGlowRenderer` — `src/main/java/klodovka/klaifmvp/render/world/JumpGlowRenderer.java`
- [x] `Frame` — `src/main/java/klodovka/klaifmvp/render/world/TrajectoryGeometry.java`
- [x] `History` — `src/main/java/klodovka/klaifmvp/render/world/TrajectoryGeometry.java`
- [x] `TexturedPoint` — `src/main/java/klodovka/klaifmvp/render/world/TrajectoryGeometry.java`
- [x] `TrajectoryGeometry` — `src/main/java/klodovka/klaifmvp/render/world/TrajectoryGeometry.java`
- [x] `HitEffectRenderer` — `src/main/java/klodovka/klaifmvp/render/world/HitEffectRenderer.java`
- [x] `JumpWaveRenderer` — `src/main/java/klodovka/klaifmvp/render/world/JumpWaveRenderer.java`
- [x] `ProceduralParticleRenderer` — `src/main/java/klodovka/klaifmvp/render/world/ProceduralParticleRenderer.java`
- [x] `Shape` — `src/main/java/klodovka/klaifmvp/render/world/ProceduralParticleRenderer.java`
- [x] `Sprite` — `src/main/java/klodovka/klaifmvp/render/world/ProceduralParticleRenderer.java`
- [x] `SakuraPetal` — `src/main/java/klodovka/klaifmvp/render/world/SakuraPetal.java`
- [x] `JumpCircleRenderer` — `src/main/java/klodovka/klaifmvp/render/world/JumpCircleRenderer.java`
- [x] `PlayerBoxRenderer` — `src/main/java/klodovka/klaifmvp/render/world/PlayerBoxRenderer.java`
- [x] `Face` — `src/main/java/klodovka/klaifmvp/render/world/PlayerBoxGeometry.java`
- [x] `PlayerBoxGeometry` — `src/main/java/klodovka/klaifmvp/render/world/PlayerBoxGeometry.java`
- [x] `Segment` — `src/main/java/klodovka/klaifmvp/render/world/PlayerBoxGeometry.java`
- [x] `ImportedSkyRenderer` — `src/main/java/klodovka/klaifmvp/render/world/ImportedSkyRenderer.java`
- [x] `WorldEffectRegistry` — `src/main/java/klodovka/klaifmvp/render/world/WorldEffectRegistry.java`
- [x] `SpawnCameraAnimation` — `src/main/java/klodovka/klaifmvp/render/world/SpawnCameraAnimation.java`
- [x] `Box` — `src/main/java/klodovka/klaifmvp/render/world/CrystalAuraEspRenderer.java`
- [x] `CrystalAuraEspRenderer` — `src/main/java/klodovka/klaifmvp/render/world/CrystalAuraEspRenderer.java`
- [x] `RenderCall` — `src/main/java/klodovka/klaifmvp/render/world/WorldEffect.java`
- [x] `WorldEffect` — `src/main/java/klodovka/klaifmvp/render/world/WorldEffect.java`
- [x] `AmbienceBlockModels` — `src/main/java/klodovka/klaifmvp/render/world/AmbienceBlockModels.java`
- [x] `LoweredBlockModel` — `src/main/java/klodovka/klaifmvp/render/world/LoweredBlockModel.java`
- [x] `LoweredPart` — `src/main/java/klodovka/klaifmvp/render/world/LoweredBlockModel.java`
- [x] `FullscreenQuad` — `src/main/java/klodovka/klaifmvp/render/world/FullscreenQuad.java`

## Batch 95 — `klodovka.klaifmvp.render.world` (3 classes)

- [x] `SceneCapture` — `src/main/java/klodovka/klaifmvp/render/world/SceneCapture.java`
- [x] `WorldDepthSnapshot` — `src/main/java/klodovka/klaifmvp/render/world/WorldDepthSnapshot.java`
- [x] `WorldRenderContext` — `src/main/java/klodovka/klaifmvp/render/world/WorldRenderContext.java`

## Batch 96 — `klodovka.klaifmvp.rotation` (10 classes)

- [x] `RotationNoise` — `src/main/java/klodovka/klaifmvp/rotation/RotationNoise.java`
- [x] `RotationManager` — `src/main/java/klodovka/klaifmvp/rotation/RotationManager.java`
- [x] `MovementCorrection` — `src/main/java/klodovka/klaifmvp/rotation/MovementCorrection.java`
- [x] `FlightAimGeometry` — `src/main/java/klodovka/klaifmvp/rotation/FlightAimGeometry.java`
- [x] `RotationController` — `src/main/java/klodovka/klaifmvp/rotation/RotationController.java`
- [x] `HumanAimMath` — `src/main/java/klodovka/klaifmvp/rotation/HumanAimMath.java`
- [x] `Rotation` — `src/main/java/klodovka/klaifmvp/rotation/Rotation.java`
- [x] `HumanAimParameters` — `src/main/java/klodovka/klaifmvp/rotation/HumanAimParameters.java`
- [x] `RotationPhase` — `src/main/java/klodovka/klaifmvp/rotation/RotationPhase.java`
- [x] `SentMovementState` — `src/main/java/klodovka/klaifmvp/rotation/SentMovementState.java`

## Batch 97 — `klodovka.klaifmvp.rotation.mode` (8 classes)

- [x] `LegitRotation` — `src/main/java/klodovka/klaifmvp/rotation/mode/LegitRotation.java`
- [x] `FunTimeRotation` — `src/main/java/klodovka/klaifmvp/rotation/mode/FunTimeRotation.java`
- [x] `CubicRotation` — `src/main/java/klodovka/klaifmvp/rotation/mode/CubicRotation.java`
- [x] `OscillatingRotation` — `src/main/java/klodovka/klaifmvp/rotation/mode/OscillatingRotation.java`
- [x] `DirectRotation` — `src/main/java/klodovka/klaifmvp/rotation/mode/DirectRotation.java`
- [x] `LerpRotation` — `src/main/java/klodovka/klaifmvp/rotation/mode/LerpRotation.java`
- [x] `NeuroRotation` — `src/main/java/klodovka/klaifmvp/rotation/mode/NeuroRotation.java`
- [x] `RotationMode` — `src/main/java/klodovka/klaifmvp/rotation/mode/RotationMode.java`

## Batch 98 — `klodovka.klaifmvp.screen.clickgui` (29 classes)

- [x] `CounterStrikeGui` — `src/main/java/klodovka/klaifmvp/screen/clickgui/CounterStrikeGui.java`
- [x] `CardLayout` — `src/main/java/klodovka/klaifmvp/screen/clickgui/DropdownGui.java`
- [x] `DropdownGui` — `src/main/java/klodovka/klaifmvp/screen/clickgui/DropdownGui.java`
- [x] `FitKey` — `src/main/java/klodovka/klaifmvp/screen/clickgui/DropdownGui.java`
- [x] `Hit` — `src/main/java/klodovka/klaifmvp/screen/clickgui/DropdownGui.java`
- [x] `MarqueeKey` — `src/main/java/klodovka/klaifmvp/screen/clickgui/DropdownGui.java`
- [x] `MarqueeState` — `src/main/java/klodovka/klaifmvp/screen/clickgui/DropdownGui.java`
- [x] `SettingLayout` — `src/main/java/klodovka/klaifmvp/screen/clickgui/DropdownGui.java`
- [x] `WidthKey` — `src/main/java/klodovka/klaifmvp/screen/clickgui/DropdownGui.java`
- [x] `CircleBounds` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiCanvas.java`
- [x] `ClickGuiCanvas` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiCanvas.java`
- [x] `Clip` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiCanvas.java`
- [x] `Control` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiCanvas.java`
- [x] `Hit` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiCanvas.java`
- [x] `ItemDraw` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiCanvas.java`
- [x] `Scope` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiCanvas.java`
- [x] `ColorPicker` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ColorPicker.java`
- [x] `CosmeticsPage` — `src/main/java/klodovka/klaifmvp/screen/clickgui/CosmeticsPage.java`
- [x] `ClickGuiAnimation` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiAnimation.java`
- [x] `Value` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiAnimation.java`
- [x] `CardLayout` — `src/main/java/klodovka/klaifmvp/screen/clickgui/CardLayout.java`
- [x] `Cell` — `src/main/java/klodovka/klaifmvp/screen/clickgui/CardLayout.java`
- [x] `HsvColor` — `src/main/java/klodovka/klaifmvp/screen/clickgui/HsvColor.java`
- [x] `ColorHistory` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ColorHistory.java`
- [x] `ModuleSearch` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ModuleSearch.java`
- [x] `ClickGuiManager` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiManager.java`
- [x] `ClickGuiSurface` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiSurface.java`
- [x] `ClickGuiCategory` — `src/main/java/klodovka/klaifmvp/screen/clickgui/ClickGuiCategory.java`
- [x] `GuiInputRouter` — `src/main/java/klodovka/klaifmvp/screen/clickgui/GuiInputRouter.java`

## Batch 99 — `klodovka.klaifmvp.screen.editor` (2 classes)

- [x] `HandsEditorScreen` — `src/main/java/klodovka/klaifmvp/screen/editor/HandsEditorScreen.java`
- [x] `EditorGeometry` — `src/main/java/klodovka/klaifmvp/screen/editor/EditorGeometry.java`

## Batch 100 — `klodovka.klaifmvp.screen.menu` (6 classes)

- [x] `AccountDialog` — `src/main/java/klodovka/klaifmvp/screen/menu/MainMenuScreen.java`
- [x] `AccountHit` — `src/main/java/klodovka/klaifmvp/screen/menu/MainMenuScreen.java`
- [x] `Action` — `src/main/java/klodovka/klaifmvp/screen/menu/MainMenuScreen.java`
- [x] `DissolvingAccount` — `src/main/java/klodovka/klaifmvp/screen/menu/MainMenuScreen.java`
- [x] `MainMenuScreen` — `src/main/java/klodovka/klaifmvp/screen/menu/MainMenuScreen.java`
- [x] `MarqueeState` — `src/main/java/klodovka/klaifmvp/screen/menu/MainMenuScreen.java`

## Batch 101 — `klodovka.klaifmvp.screen.server` (3 classes)

- [x] `FeaturedServerEntry` — `src/main/java/klodovka/klaifmvp/screen/server/FeaturedServerEntry.java`
- [x] `ServerRedirects` — `src/main/java/klodovka/klaifmvp/screen/server/ServerRedirects.java`
- [x] `ServerGroupHeader` — `src/main/java/klodovka/klaifmvp/screen/server/ServerGroupHeader.java`

## Batch 102 — `klodovka.klaifmvp.server` (7 classes)

- [x] `FunTimeAdapter` — `src/main/java/klodovka/klaifmvp/server/ServerAdapters.java`
- [x] `GenericAdapter` — `src/main/java/klodovka/klaifmvp/server/ServerAdapters.java`
- [x] `HolyWorldAdapter` — `src/main/java/klodovka/klaifmvp/server/ServerAdapters.java`
- [x] `ReallyWorldAdapter` — `src/main/java/klodovka/klaifmvp/server/ServerAdapters.java`
- [x] `ServerAdapters` — `src/main/java/klodovka/klaifmvp/server/ServerAdapters.java`
- [x] `ServerProfile` — `src/main/java/klodovka/klaifmvp/server/ServerProfile.java`
- [x] `ServerAdapter` — `src/main/java/klodovka/klaifmvp/server/ServerAdapter.java`

## Batch 103 — `klodovka.klaifmvp.server.item` (14 classes)

- [x] `AttributeSignature` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `Category` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `DonItem` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `DonorItemCatalog` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `EffectSignature` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `FunTime` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `HolyWorld` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `Index` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `LoreEffectSignature` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `MatchRule` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `NbtMarker` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `PotionEffectProfile` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `Server` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`
- [x] `StackView` — `src/main/java/klodovka/klaifmvp/server/item/DonorItemCatalog.java`

## Batch 104 — `klodovka.klaifmvp.server.trap` (7 classes)

- [x] `Change` — `src/main/java/klodovka/klaifmvp/server/trap/TrapEventTracker.java`
- [x] `Cluster` — `src/main/java/klodovka/klaifmvp/server/trap/TrapEventTracker.java`
- [x] `Pos` — `src/main/java/klodovka/klaifmvp/server/trap/TrapEventTracker.java`
- [x] `Sound` — `src/main/java/klodovka/klaifmvp/server/trap/TrapEventTracker.java`
- [x] `Timer` — `src/main/java/klodovka/klaifmvp/server/trap/TrapEventTracker.java`
- [x] `TrapEventTracker` — `src/main/java/klodovka/klaifmvp/server/trap/TrapEventTracker.java`
- [x] `TrapTimerOverlay` — `src/main/java/klodovka/klaifmvp/server/trap/TrapTimerOverlay.java`

## Batch 105 — `klodovka.klaifmvp.setting` (14 classes)

- [x] `BindSetting` — `src/main/java/klodovka/klaifmvp/setting/BindSetting.java`
- [x] `Meta` — `src/main/java/klodovka/klaifmvp/setting/BindSetting.java`
- [x] `MultiSelectSetting` — `src/main/java/klodovka/klaifmvp/setting/MultiSelectSetting.java`
- [x] `Setting` — `src/main/java/klodovka/klaifmvp/setting/Setting.java`
- [x] `WarningLevel` — `src/main/java/klodovka/klaifmvp/setting/Setting.java`
- [x] `MouseBindSetting` — `src/main/java/klodovka/klaifmvp/setting/MouseBindSetting.java`
- [x] `ModeSetting` — `src/main/java/klodovka/klaifmvp/setting/ModeSetting.java`
- [x] `StringSetting` — `src/main/java/klodovka/klaifmvp/setting/StringSetting.java`
- [x] `ColorSetting` — `src/main/java/klodovka/klaifmvp/setting/ColorSetting.java`
- [x] `KeySetSetting` — `src/main/java/klodovka/klaifmvp/setting/KeySetSetting.java`
- [x] `NumberSetting` — `src/main/java/klodovka/klaifmvp/setting/NumberSetting.java`
- [x] `ButtonSetting` — `src/main/java/klodovka/klaifmvp/setting/ButtonSetting.java`
- [x] `BooleanSetting` — `src/main/java/klodovka/klaifmvp/setting/BooleanSetting.java`
- [x] `SyncedColor` — `src/main/java/klodovka/klaifmvp/setting/SyncedColor.java`

## Batch 106 — `klodovka.klaifmvp.staff` (26 classes)

- [x] `StaffNameParser` — `src/main/java/klodovka/klaifmvp/staff/StaffNameParser.java`
- [x] `ChatHit` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `Entity` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `Entry` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `Found` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `Player` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `Source` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `StaffListTracker` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `Status` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `Team` — `src/main/java/klodovka/klaifmvp/staff/StaffListTracker.java`
- [x] `Match` — `src/main/java/klodovka/klaifmvp/staff/StaffPacketEvidence.java`
- [x] `StaffPacketEvidence` — `src/main/java/klodovka/klaifmvp/staff/StaffPacketEvidence.java`
- [x] `Stamp` — `src/main/java/klodovka/klaifmvp/staff/StaffPacketEvidence.java`
- [x] `Contact` — `src/main/java/klodovka/klaifmvp/staff/StaffSocialEvidence.java`
- [x] `Recent` — `src/main/java/klodovka/klaifmvp/staff/StaffSocialEvidence.java`
- [x] `StaffSocialEvidence` — `src/main/java/klodovka/klaifmvp/staff/StaffSocialEvidence.java`
- [x] `Player` — `src/main/java/klodovka/klaifmvp/staff/SocialPlayerSnapshot.java`
- [x] `SocialPlayerSnapshot` — `src/main/java/klodovka/klaifmvp/staff/SocialPlayerSnapshot.java`
- [x] `Observation` — `src/main/java/klodovka/klaifmvp/staff/StaffPacketCapture.java`
- [x] `Session` — `src/main/java/klodovka/klaifmvp/staff/StaffPacketCapture.java`
- [x] `StaffPacketCapture` — `src/main/java/klodovka/klaifmvp/staff/StaffPacketCapture.java`
- [x] `StaffNameRegistry` — `src/main/java/klodovka/klaifmvp/staff/StaffNameRegistry.java`
- [x] `Finding` — `src/main/java/klodovka/klaifmvp/staff/StaffVisibilityTracker.java`
- [x] `Player` — `src/main/java/klodovka/klaifmvp/staff/StaffVisibilityTracker.java`
- [x] `StaffVisibilityTracker` — `src/main/java/klodovka/klaifmvp/staff/StaffVisibilityTracker.java`
- [x] `DefaultStaffNames` — `src/main/java/klodovka/klaifmvp/staff/DefaultStaffNames.java`

## Batch 107 — `klodovka.klaifmvp.util` (11 classes)

- [x] `Colors` — `src/main/java/klodovka/klaifmvp/util/Colors.java`
- [x] `NbtCapture` — `src/main/java/klodovka/klaifmvp/util/NbtCapture.java`
- [x] `NpcDetection` — `src/main/java/klodovka/klaifmvp/util/NpcDetection.java`
- [x] `UnhookState` — `src/main/java/klodovka/klaifmvp/util/UnhookState.java`
- [x] `Bridge` — `src/main/java/klodovka/klaifmvp/util/ProtocolVersion.java`
- [x] `Holder` — `src/main/java/klodovka/klaifmvp/util/ProtocolVersion.java`
- [x] `ProtocolVersion` — `src/main/java/klodovka/klaifmvp/util/ProtocolVersion.java`
- [x] `ScriptedMovement` — `src/main/java/klodovka/klaifmvp/util/ScriptedMovement.java`
- [x] `Version` — `src/main/java/klodovka/klaifmvp/util/ProtocolVersion.java`
- [x] `PowderSnow` — `src/main/java/klodovka/klaifmvp/util/PowderSnow.java`
- [x] `SilentPackets` — `src/main/java/klodovka/klaifmvp/util/SilentPackets.java`

## Batch 108 — `klodovka.klaifmvp.util.math` (2 classes)

- [x] `PerlinNoise` — `src/main/java/klodovka/klaifmvp/util/math/PerlinNoise.java`
- [x] `InterpolationMath` — `src/main/java/klodovka/klaifmvp/util/math/InterpolationMath.java`

## Batch 109 — `klodovka.klaifmvp.util.time` (1 classes)

- [x] `MillisecondTimer` — `src/main/java/klodovka/klaifmvp/util/time/MillisecondTimer.java`

## Batch 110 — `klodovka.klaifmvp.voice` (12 classes)

- [x] `Filter` — `src/main/java/klodovka/klaifmvp/voice/VoiceEqualizer.java`
- [x] `VoiceEqualizer` — `src/main/java/klodovka/klaifmvp/voice/VoiceEqualizer.java`
- [x] `Devices` — `src/main/java/klodovka/klaifmvp/voice/VoiceSession.java`
- [x] `Frame` — `src/main/java/klodovka/klaifmvp/voice/VoiceSession.java`
- [x] `Playback` — `src/main/java/klodovka/klaifmvp/voice/VoiceSession.java`
- [x] `State` — `src/main/java/klodovka/klaifmvp/voice/VoiceSession.java`
- [x] `VoiceSession` — `src/main/java/klodovka/klaifmvp/voice/VoiceSession.java`
- [x] `AutomaticMicrophoneGain` — `src/main/java/klodovka/klaifmvp/voice/AutomaticMicrophoneGain.java`
- [x] `VoiceAudioEffects` — `src/main/java/klodovka/klaifmvp/voice/VoiceAudioEffects.java`
- [x] `MicrophoneDevice` — `src/main/java/klodovka/klaifmvp/voice/MicrophoneDevice.java`
- [x] `ProximityVoice` — `src/main/java/klodovka/klaifmvp/voice/ProximityVoice.java`
- [x] `SpeakerDevice` — `src/main/java/klodovka/klaifmvp/voice/SpeakerDevice.java`
