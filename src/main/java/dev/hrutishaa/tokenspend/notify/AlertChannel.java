package dev.hrutishaa.tokenspend.notify;

import dev.hrutishaa.tokenspend.digest.DigestResponse;
import dev.hrutishaa.tokenspend.domain.WasteAlert;

public interface AlertChannel {

    void sendAlert(WasteAlert alert);

    void sendDigest(DigestResponse digest);
}
