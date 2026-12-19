/** Account discovery lifecycle; the existing Connect transport is used without a new wire protocol. */
export class AccountDeviceDiscovery {
  private owner: string | null = null;
  private epoch = 0;
  private timer: ReturnType<typeof setTimeout> | undefined;
  private serial: Promise<void> = Promise.resolve();
  private failures = 0;
  private successes = 0;
  constructor(private readonly io: {
    current: () => string | null;
    fresh: () => Promise<string>;
    read: (identity: string) => Promise<string | null>;
    write: (group: string, replace: boolean, identity: string) => Promise<void>;
    adopt: (group: string, identity: string) => void;
    status: (message: string) => void;
    pollMs?: number;
    retryMs?: number;
  }) {}
  start(identity: string | null, idle = 'Sign in to the same YouTube Music account on your devices.'): void {
    if (identity === this.owner && identity !== null) return;
    this.stop();
    this.owner = identity;
    this.failures = 0;
    this.successes = 0;
    if (identity === null) { this.io.status(idle); return; }
    void this.refresh();
  }
  stop(): void {
    this.epoch++;
    clearTimeout(this.timer);
    this.timer = undefined;
    this.owner = null;
  }
  refresh(push = false): Promise<void> {
    clearTimeout(this.timer);
    const identity = this.owner;
    const epoch = ++this.epoch;
    if (!identity) return Promise.resolve();
    const valid = () => epoch === this.epoch && identity === this.owner;
    const task = this.serial.then(async () => {
      if (!valid()) return;
      this.io.status("Finding your account's devices…");
      let next = this.io.pollMs ?? 60_000;
      let replace = push;
      try {
        const kept = push ? null : await this.io.read(identity);
        if (!valid()) return;
        let group = kept;
        if (!group) {
          const candidate = push ? this.io.current() ?? await this.io.fresh() : await this.io.fresh();
          if (!valid()) return;
          await this.io.write(candidate, push, identity);
          if (!valid()) return;
          group = await this.io.read(identity);
          if (!group) throw new Error('The account record is not visible yet');
        }
        if (!valid()) return;
        this.io.adopt(group, identity);
        this.io.status('Account connected. Open ECHO on your other devices.');
        this.failures = 0;
        replace = false;
        if (this.successes++ < 2) next = 3_000;
      } catch {
        if (!valid()) return;
        this.io.status("Couldn't reach your account. Retrying automatically…");
        next = Math.min(next, (this.io.retryMs ?? 2_000) * 2 ** Math.min(this.failures++, 5));
      }
      if (valid()) this.timer = setTimeout(() => { void this.refresh(replace); }, next);
    });
    this.serial = task.catch(() => undefined);
    return task;
  }
}
