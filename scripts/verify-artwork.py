from pathlib import Path
from zipfile import ZipFile
archive = Path("app/src/main/assets/exercise-artwork.zip")
required = set("pushup diamond pike dip floorpress dbpress thruster curlpress pullup chin barrow row hang gripper squat kbgoblet reverse_lunge dbrdl kbdead dbcalf wall_sit squat_jump plank side_plank deadbug bird_dog hollow bridge mountain knee_raise rower treadmill rope burpee jack high_knee bear rowsteady march monkey rings wheels heaven ascending rotate flying infinite cargo kbswing kbswingone kbsumo dbfront dblateral curl bandpull bandrow goodmorning bandwalk bandcurl dbsuitmarch farmer_reference suitcase_reference curl_reference".split())
with ZipFile(archive) as z:
    for key in required:
        name = f"exercise_artwork/{key}.webp"
        data = z.read(name)
        assert data[:4] == b"RIFF" and data[8:12] == b"WEBP", name
    assert z.testzip() is None
print(f"Verified {len(required)} offline exercise illustrations")
