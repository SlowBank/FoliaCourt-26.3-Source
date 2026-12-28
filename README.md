# FoliaCourt (Minecraft 26.3)

A native Folia 26.3 court & lawsuit plugin with Vault economy fines, courtroom teleportation (`teleportAsync`), and case tracking.

## Commands
- `/court sue <player> <reason>` — Open a new court case against a player (`court.use`)
- `/court list` — List all open court cases (`court.use`)
- `/court setroom` — Set the courtroom teleport location (`court.judge`)
- `/court summon <caseId>` — Teleport the plaintiff, defendant, and judge to the courtroom (`court.judge`)
- `/court fine <player> <amount>` — Deduct a fine via Vault economy (`court.judge`)
- `/court close <caseId> <verdict>` — Close a case with a final verdict (`court.judge`)

## Building on GitHub
1. Upload all extracted files (including the hidden `.github` folder) to a GitHub repository.
2. Open the **Actions** tab and click **Build FoliaCourt JAR** (or push a commit).
3. Download the **FoliaCourt-26.3** artifact at the bottom of the completed workflow run.
