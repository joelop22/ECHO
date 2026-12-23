import {generateKeyPairSync,createPrivateKey,createPublicKey} from 'node:crypto';
import {existsSync,mkdirSync,readFileSync,writeFileSync} from 'node:fs';
mkdirSync('.echo-update-signing',{recursive:true,mode:0o700});mkdirSync('public-key',{recursive:true});
const path='.echo-update-signing/private.pem';
const secret=process.env.DESKTOP_UPDATE_SIGNING_KEY?.trim();
if(secret)writeFileSync(path,secret+'\n',{mode:0o600});
if(!existsSync(path)){
 if(existsSync('keys/echo-update-ed25519.pem'))throw Error('Update signing key unavailable. Restore DESKTOP_UPDATE_SIGNING_KEY; refusing to rotate installed devices to another key.');
 writeFileSync(path,generateKeyPairSync('ed25519').privateKey.export({type:'pkcs8',format:'pem'}),{mode:0o600});
}
const key=createPrivateKey(readFileSync(path));if(key.asymmetricKeyType!=='ed25519')throw Error('Wrong update key type');
const publicKey=createPublicKey(key).export({type:'spki',format:'pem'}).toString();
if(existsSync('keys/echo-update-ed25519.pem')&&readFileSync('keys/echo-update-ed25519.pem','utf8').trim()!==publicKey.trim())throw Error('Update signing identity changed; release stopped');
writeFileSync('public-key/desktop-update-ed25519.pem',publicKey);
console.log('ECHO release verification identity ready');
