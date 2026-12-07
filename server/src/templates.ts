import type { Extras, NavItem } from "./extras.js";

/** Starting points per website type. Applying one pre-fills the create form; everything stays editable. */
export interface AppTemplate {
  id: string;
  category: Extras["category"];
  title: string;
  description: string;
  themeColor: string;
  secondaryColor: string;
  app: { pullToRefresh?: boolean; loader?: boolean; fullScreenMode?: boolean; navigationButtons?: boolean; externalLinksInBrowser?: boolean; notificationsEnabled?: boolean; orientation?: string };
  extras: Partial<Extras>;
}

const nav = (title: string, url: string, icon: NavItem["icon"]): NavItem => ({ title, url, icon });

export const TEMPLATES: AppTemplate[] = [
  {
    id: "blank", category: "other", title: "Blank", description: "Just your website, nothing extra.",
    themeColor: "#6750A4", secondaryColor: "#FF4081", app: {}, extras: {},
  },
  {
    id: "business", category: "business", title: "Business / Company", description: "Side menu, WhatsApp button, share.",
    themeColor: "#0B57D0", secondaryColor: "#00BFA5", app: { pullToRefresh: true },
    extras: {
      toolbarEnabled: true, drawerEnabled: true,
      drawerItems: [nav("Home", "/", "home"), nav("Services", "/services", "grid"), nav("About us", "/about", "info"), nav("Contact", "/contact", "mail")],
      fabEnabled: true, fabAction: "whatsapp", fabIcon: "whatsapp", fabColor: "#25D366", exitConfirmation: true,
    },
  },
  {
    id: "store", category: "store", title: "Online store", description: "Bottom bar with Shop, Cart and Account.",
    themeColor: "#E65100", secondaryColor: "#FFC107", app: { pullToRefresh: true, notificationsEnabled: true },
    extras: {
      bottomBarEnabled: true,
      bottomBarItems: [nav("Home", "/", "home"), nav("Shop", "/shop", "bag"), nav("Cart", "/cart", "cart"), nav("Account", "/my-account", "user")],
      ratingDialogEnabled: true, exitConfirmation: true,
    },
  },
  {
    id: "blog", category: "blog", title: "Blog", description: "Toolbar, side menu and share.",
    themeColor: "#37474F", secondaryColor: "#FF7043", app: { pullToRefresh: true },
    extras: {
      toolbarEnabled: true, drawerEnabled: true,
      drawerItems: [nav("Home", "/", "home"), nav("Search", "/?s=", "search"), nav("About", "/about", "info")],
      fabEnabled: true, fabAction: "share", fabIcon: "share",
    },
  },
  {
    id: "news", category: "news", title: "News portal", description: "Bottom bar, notifications, rating prompt.",
    themeColor: "#B71C1C", secondaryColor: "#212121", app: { pullToRefresh: true, notificationsEnabled: true },
    extras: {
      bottomBarEnabled: true,
      bottomBarItems: [nav("Top", "/", "news"), nav("Latest", "/latest", "list"), nav("Search", "/search", "search"), nav("Videos", "/videos", "video")],
      ratingDialogEnabled: true,
    },
  },
  {
    id: "education", category: "education", title: "LMS / School", description: "Courses and dashboard tabs, uploads on.",
    themeColor: "#2E7D32", secondaryColor: "#FFB300", app: { pullToRefresh: true },
    extras: {
      bottomBarEnabled: true,
      bottomBarItems: [nav("Home", "/", "home"), nav("Courses", "/courses", "book"), nav("My learning", "/dashboard", "list"), nav("Profile", "/profile", "user")],
      keepScreenOn: true,
    },
  },
  {
    id: "saas", category: "saas", title: "SaaS / Dashboard", description: "Full app feel, no pull-to-refresh.",
    themeColor: "#263238", secondaryColor: "#7C4DFF", app: { pullToRefresh: false, externalLinksInBrowser: true },
    extras: { toolbarEnabled: false, exitConfirmation: true, doubleBackToExit: false },
  },
  {
    id: "portfolio", category: "portfolio", title: "Portfolio", description: "Full screen with a side menu.",
    themeColor: "#111111", secondaryColor: "#FFD54F", app: { fullScreenMode: true },
    extras: { drawerEnabled: true, toolbarEnabled: true, drawerItems: [nav("Work", "/", "grid"), nav("About", "/about", "user"), nav("Contact", "/contact", "mail")] },
  },
  {
    id: "restaurant", category: "restaurant", title: "Restaurant", description: "Menu and order tabs, call button.",
    themeColor: "#BF360C", secondaryColor: "#FFCA28", app: { pullToRefresh: true },
    extras: {
      bottomBarEnabled: true,
      bottomBarItems: [nav("Home", "/", "home"), nav("Menu", "/menu", "list"), nav("Order", "/order", "cart"), nav("Find us", "/contact", "map")],
      fabEnabled: true, fabAction: "call", fabIcon: "phone",
    },
  },
  {
    id: "social", category: "social", title: "Community / Social", description: "Uploads, camera, notifications.",
    themeColor: "#1565C0", secondaryColor: "#FF4081", app: { pullToRefresh: true, notificationsEnabled: true },
    extras: {
      bottomBarEnabled: true,
      bottomBarItems: [nav("Feed", "/", "home"), nav("Chat", "/messages", "chat"), nav("Alerts", "/notifications", "bell"), nav("Me", "/profile", "user")],
    },
  },
];
