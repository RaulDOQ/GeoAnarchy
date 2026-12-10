package me.rauldoq.geoAnarchy.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** t190: which commands send mail, so a muted player can't use them. */
class MutedChatTest {

    @Test
    void sendingMail() {
        assertTrue(MutedChat.sendsMail("/mail send Ana oi"));
        assertTrue(MutedChat.sendsMail("/MAIL SEND Ana oi"));
        assertTrue(MutedChat.sendsMail("/essentials:mail sendall oi"));
        assertTrue(MutedChat.sendsMail("/email sendtemp Ana 1d oi"));
        assertTrue(MutedChat.sendsMail("/memo sendtempall 1d oi"));
    }

    @Test
    void notSendingMail() {
        assertFalse(MutedChat.sendsMail("/mail"));
        assertFalse(MutedChat.sendsMail("/mail read"));
        assertFalse(MutedChat.sendsMail("/mail clear"));
        assertFalse(MutedChat.sendsMail("/mailbox send Ana oi"));
        assertFalse(MutedChat.sendsMail("/msg Ana send"));
    }
}
