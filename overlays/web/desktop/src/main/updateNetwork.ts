import { execFile } from 'node:child_process';
import { join } from 'node:path';
/** Windows' own connection-cost API. An unknown network never opts into automatic downloads. */
export function unmeteredNetwork(): Promise<boolean> {
  if (process.platform !== 'win32') return Promise.resolve(false);
  return new Promise(resolve => {
    const shell=join(process.env.SystemRoot || 'C:\\Windows','System32','WindowsPowerShell','v1.0','powershell.exe');
    const script='[Windows.Networking.Connectivity.NetworkInformation,Windows.Networking.Connectivity,ContentType=WindowsRuntime] | Out-Null; $p=[Windows.Networking.Connectivity.NetworkInformation]::GetInternetConnectionProfile(); if($p){$p.GetConnectionCost().NetworkCostType.ToString()}';
    execFile(shell,['-NoProfile','-NonInteractive','-Command',script],{timeout:8000,windowsHide:true,maxBuffer:4096},(error,stdout)=>resolve(!error&&stdout.trim()==='Unrestricted'));
  });
}
