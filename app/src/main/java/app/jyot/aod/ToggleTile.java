package app.jyot.aod;

import android.annotation.TargetApi;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

@TargetApi(24)
public class ToggleTile extends TileService {
    @Override public void onStartListening() { paint(); }

    @Override public void onClick() {
        P.set(P.ON, !P.on());
        AodService.sync(this);
        paint();
    }

    private void paint() {
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(P.on() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
