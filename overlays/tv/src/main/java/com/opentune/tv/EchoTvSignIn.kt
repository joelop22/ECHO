package com.opentune.tv

import androidx.compose.runtime.*
import com.opentune.data.account.AccountStore
import com.opentune.data.account.InternetSignInReceiver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun EchoTvSignInPanel(onClose: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf(CodeState.Waiting) }
    var link by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Preparing an encrypted internet connection…") }
    LaunchedEffect(attempt) {
        state=CodeState.Waiting;link=null
        try {
            val receiver=withContext(Dispatchers.IO) { InternetSignInReceiver() }
            link=receiver.link;state=CodeState.Ready
            status="On your phone, sign in to YouTube Music in ECHO 0.4.1 or newer. Open Profile → Your devices → Sign in a computer, scan this TV code and approve. Wi-Fi, Ethernet and mobile data can be on different networks. This code lasts two minutes."
            withContext(Dispatchers.IO) { receiver.receive { cookie -> AccountStore.signIn(cookie); true } }
            state=CodeState.Done;status="Signed in. Your YouTube Music account is connected to ECHO TV."
            delay(1_800);onClose()
        } catch (_: TimeoutCancellationException) { state=CodeState.Expired;status="This code expired. Choose New code and scan it while both apps are online." }
        catch(e: CancellationException) { throw e }
        catch (_: Exception) { state=CodeState.Expired;status="Could not complete sign-in. Check internet access on the TV and phone, then choose New code." }
    }
    PhoneCodePanel("Sign in to ECHO TV",status,link,state,{attempt++},onClose)
}
