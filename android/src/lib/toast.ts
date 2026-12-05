type Listener = (msg: string) => void;

let listener: Listener | null = null;

export function toast(msg: string) {
  listener?.(msg);
}

export function registerToast(fn: Listener | null) {
  listener = fn;
}
