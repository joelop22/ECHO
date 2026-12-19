package com.opentune.data.connect

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class AccountDeviceDiscoveryTest {
    private suspend fun until(check: () -> Boolean) = withTimeout(2500) { while (!check()) delay(2) }
    @Test fun lateSignInDiscoversWithoutPairingAndReadFailureNeverCreatesARecord() = runBlocking {
        var reads=0;var writes=0;var adopted:String?=null
        val d=AccountDeviceDiscovery(this,{null},{"fresh"},{if(++reads==1) error("offline") else "account-group"},{_,_,_->writes++},{g,_->adopted=g},pollMs=500,retryMs=5,settleMs=0)
        d.start(null);delay(10);assertEquals(0,reads)
        try {d.start("account-A");until {adopted!=null};assertEquals("account-group",adopted);assertEquals(0,writes);assertTrue(reads>=2)} finally {d.start(null)}
    }
    @Test fun aFirstLoginReadsBackTheWinningAccountRecordRatherThanItsLocalCandidate() = runBlocking {
        var kept:String?=null;var adopted:String?=null;var candidate:String?=null
        val d=AccountDeviceDiscovery(this,{"old-manual-group"},{"fresh-account-group"},{kept},{g,replace,_->candidate=g;assertFalse(replace);kept="concurrent-winner"},{g,_->adopted=g},pollMs=500,retryMs=5,settleMs=0)
        try {d.start("account-A");until {adopted!=null};assertEquals("fresh-account-group",candidate);assertEquals("concurrent-winner",adopted)} finally {d.start(null)}
    }
    @Test fun phoneTvAndComputerConvergeEvenWhenTheirFirstLoginsRace() = runBlocking {
        val records=java.util.concurrent.ConcurrentSkipListMap<String,String>()
        val adopted=mutableMapOf<String,String>();val allWriting=CompletableDeferred<Unit>();var writes=0
        val devices=listOf("phone","tv","computer").map {name->
            AccountDeviceDiscovery(this,{null},{name},{records.firstEntry()?.value},{g,_,_->
                if(++writes==3) allWriting.complete(Unit)
                allWriting.await();records[g]=g
            },{g,_->adopted[name]=g},pollMs=20,retryMs=5,settleMs=5)
        }
        try {devices.forEach {it.start("same-account")};until {adopted.size==3 && adopted.values.all {it==records.firstEntry()?.value}};assertEquals(setOf("computer"),adopted.values.toSet())} finally {devices.forEach {it.start(null)}}
    }
    @Test fun accountSwitchDiscardsAnOldResponseAndSignOutStopsRetries() = runBlocking {
        var active="A";var adopted:String?=null;var reads=0;val held=CompletableDeferred<Unit>()
        val d=AccountDeviceDiscovery(this,{null},{"fresh"},{val captured=active;reads++;if(captured=="A") withContext(NonCancellable) {held.await()};"group-$captured"},{_,_,_->fail("No writes expected")},{g,_->adopted=g},pollMs=20,retryMs=5,settleMs=0)
        try {
            d.start("A");until {reads==1};active="B";d.start("B");held.complete(Unit)
            until {adopted=="group-B"};assertEquals("group-B",adopted)
            d.start(null);delay(5);val after=reads;delay(40);assertEquals(after,reads)
        } finally {held.complete(Unit);d.start(null)}
    }
    @Test fun refreshIsSerializedAndSeesAnAccountRecordChangedOnAnotherDevice() = runBlocking {
        var inFlight=0;var peak=0;var kept="first";var adopted:String?=null
        val d=AccountDeviceDiscovery(this,{null},{"new"},{inFlight++;peak=maxOf(peak,inFlight);try {delay(8);kept} finally {inFlight--}},{_,_,_->},{g,_->adopted=g},pollMs=1000,retryMs=5,settleMs=0)
        try {d.start("A");until {adopted=="first"};kept="changed";repeat(10) {d.refresh()};until {adopted=="changed"};assertEquals(1,peak)} finally {d.start(null)}
    }
}
