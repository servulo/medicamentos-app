import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../../core/api/api';

@Injectable({ providedIn: 'root' })
export class PushRegistrationService {
  private readonly api = inject(ApiService);
  private readonly isMobile = /Android|iPhone|iPad|iPod|Mobile/i.test(navigator.userAgent);

  async register(): Promise<string> {
    if (!('serviceWorker' in navigator) || !('PushManager' in window) || !('Notification' in window)) {
      throw new Error('Este navegador não envia notificações. Abra o aplicativo no Chrome do Android.');
    }
    if (!window.isSecureContext) {
      throw new Error('Abra o aplicativo pelo endereço HTTPS. O IP da rede local não recebe notificação.');
    }
    const permission = await Notification.requestPermission();
    if (permission !== 'granted') {
      throw new Error('Permissão de notificação negada no Android.');
    }

    const registration = await navigator.serviceWorker.register('/sw.js');
    await navigator.serviceWorker.ready;
    const publicKey = await this.publicKey();
    const subscription = await subscribe(registration, publicKey);
    const json = subscription.toJSON();
    const p256dh = json.keys?.['p256dh'];
    const auth = json.keys?.['auth'];
    if (!p256dh || !auth) {
      throw new Error('O Chrome não devolveu a inscrição de notificação.');
    }
    await firstValueFrom(this.api.registerDevice({
      endpoint: subscription.endpoint,
      p256dh,
      auth,
      isMobile: this.isMobile,
      userAgent: navigator.userAgent
    }));
    if (!this.isMobile) {
      return 'Este aparelho foi registrado, mas o aviso de dose só é enviado para o celular.';
    }
    return 'Notificações ativadas neste Android.';
  }

  private async publicKey(): Promise<string> {
    try {
      const response = await firstValueFrom(this.api.vapidPublicKey());
      return response.publicKey;
    } catch (error) {
      const message = error instanceof Error ? error.message : '';
      if (message.includes('VAPID')) {
        throw new Error('O servidor ainda não tem as chaves de notificação. Publique de novo depois de configurar o VAPID.');
      }
      throw error;
    }
  }
}

async function subscribe(registration: ServiceWorkerRegistration, publicKey: string): Promise<PushSubscription> {
  const applicationServerKey = decodeVapidKey(publicKey);
  try {
    return await registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey });
  } catch {
    const existing = await registration.pushManager.getSubscription();
    if (existing) await existing.unsubscribe();
    return registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey });
  }
}

function decodeVapidKey(base64url: string): Uint8Array<ArrayBuffer> {
  const padding = '='.repeat((4 - (base64url.length % 4)) % 4);
  const base64 = (base64url + padding).replace(/-/g, '+').replace(/_/g, '/');
  const raw = atob(base64);
  const bytes = new Uint8Array(new ArrayBuffer(raw.length));
  for (let i = 0; i < raw.length; i++) bytes[i] = raw.charCodeAt(i);
  return bytes;
}
