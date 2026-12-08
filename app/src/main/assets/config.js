// Change the name, tagline or contact details here. Nothing else needs editing.
const CONFIG = {
  appName: 'Bombastic',
  tagline: 'Every website you need, in one powerful hub',
  tiktok: { handle: 'hseb.ali', url: 'https://www.tiktok.com/@hseb.ali' },
  // appUrl opens the WhatsApp desktop app straight into your chat.
  // If WhatsApp is not installed on that PC, the normal link (url) opens in the browser instead.
  whatsapp: { number: '+923049350069', url: 'https://wa.me/923049350069', appUrl: 'whatsapp://send?phone=923049350069' }
};
CONFIG.windowTitle = CONFIG.appName + ' | TikTok: ' + CONFIG.tiktok.handle + ' | WhatsApp: ' + CONFIG.whatsapp.number;
if (typeof module !== 'undefined' && module.exports) module.exports = CONFIG;
