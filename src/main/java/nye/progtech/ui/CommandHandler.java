package nye.progtech.ui;

import nye.progtech.service.GameSession;

import java.io.IOException;

/**
 * Parancskezelő felület, amely lehetővé teszi a játék parancsainak feldolgozását
 * függetlenül a konkrét megvalósítástól.
 */
interface CommandHandler {
    void handle(GameSession session, String command) throws IOException;
}
