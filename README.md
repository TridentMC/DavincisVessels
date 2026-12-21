# Davinci's Vessels

Build with Java 25 for Minecraft 26.3 and NeoForge 26.3.0.119. MovingWorld builds alongside Davinci's Vessels from this checkout. The local Compound 26.3 checkout includes the network and UI fixes. Install it into Maven Local before building:

```powershell
Push-Location ..\Compound
.\gradlew.bat :publishAllPublicationToMavenLocal '-PversionTag=-dv26.3-SNAPSHOT'
Pop-Location
.\gradlew.bat --max-workers=2 build runGameTestServer
.\gradlew.bat --max-workers=2 runClient -Pplaytest
```

Install the shaded jar from build/libs and MovingWorld from MovingWorld/build/libs. The slim jar omits Compound. The playtest profile uses build/playtest and is removed by Gradle clean.

## Sailing

Build a disconnected hull with one helm and leave room above the pilot. Buffers stop assembly at the dock. The scan follows face connections up to 2,048 blocks. Attached buildings may become part of the ship.

Use the helm to open Ship Status. Choose Assemble Ship to inspect the hull, then Mount Ship to board. Undo restores the previous scan in this menu. Face the bow when placing the helm. Leave space on the wheel side for the pilot. A seat there belongs to the pilot; other seats carry passengers.

| Default key | Action |
| --- | --- |
| W / S | Accelerate forward / reverse |
| A / D | Steer left / right while held |
| X / Z | Ascend / descend in flight or submerge mode |
| C | Brake |
| = | Align to the grid or a nearby matching anchor |
| `\` | Disassemble |
| K | Open Ship Inventory |

Release the movement keys to coast. Ship Inventory has Align, Disassemble and a submerge switch for eligible hulls. Rename at the stationary helm. A floater reduces draft by one block. Place fuel in the engine fuel slot before departure. Gauges show heading and altitude. The extended gauge adds block count and remaining burn time.

Open an anchor, put a spare in its slot and click Link. Place the spare on the other side of the connection. Switch Mode changes a land anchor to a ship anchor or vice versa and clears its pairing. Align within 12 blocks to bring the ship anchor above its land anchor.

Select Disassemble from Ship Inventory or sneak-use the empty vessel to place it. Obstructed landings leave the vessel assembled.

Use disposable worlds during development. Legacy world migration, arbitrary modded block behavior and claim protection are unverified. MovingWorld stores block entity data during transit. It does not run a nested world.

## License

Apache 2.0. See LICENSE.
