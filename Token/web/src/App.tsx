import React, { useEffect, useMemo, useState } from 'react';
import {
  onAuthStateChanged,
  signInWithPopup,
  signOut,
  type User,
} from 'firebase/auth';
import {
  collection,
  doc,
  onSnapshot,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
} from 'firebase/firestore';
import {
  Accessibility,
  CheckCircle,
  Moon,
  Play,
  Printer,
  QrCode,
  Search,
  Share2,
  ShieldCheck,
  Store,
  Sun,
  Ticket,
  Translate,
  Volume2,
  X,
} from 'lucide-react';
import {
  auth,
  BOOTSTRAPPED_ADMIN_EMAIL,
  db,
  googleProvider,
  isFirebaseConfigured,
} from './firebase';

type Role = 'customer' | 'owner' | 'admin';

interface Business {
  id: string;
  ownerId: string;
  name: string;
  category: string;
  city: string;
  area: string;
  address: string;
  businessPhone: string;
  openHours: string;
  description: string;
  branchName: string;
  imageKey: string;
  dailyTokenLimit: number;
  avgServiceMinutes: number;
  countersCount: number;
  currentTokenNumber: number;
  lastIssuedTokenNumber: number;
  queueStatus: string;
  announcement: string;
  approvalStatus: string;
  ratingAvg: number;
  ratingCount: number;
}

interface QueueToken {
  id: string;
  customerId: string;
  customerLabel: string;
  businessId: string;
  businessName: string;
  businessOwnerId: string;
  businessCategory: string;
  serviceId: string;
  serviceName: string;
  priceInr: number;
  tokenNumber: number;
  tokenCode: string;
  slotLabel: string;
  queueType: string;
  counterNumber: number;
  status: string;
  paymentStatus: string;
  estimatedWaitMinutes: number;
  notes: string;
}

interface Report {
  id: string;
  businessName: string;
  reporterName: string;
  reason: string;
  status: string;
  adminNote: string;
}

const CATEGORIES = [
  { id: 'HOSPITAL', en: 'Hospitals & Clinics', hi: 'अस्पताल और क्लिनिक', code: 'H' },
  { id: 'DOCTOR', en: 'Doctors & Dentists', hi: 'डॉक्टर और डेंटिस्ट', code: 'D' },
  { id: 'PHARMACY', en: 'Medical Stores', hi: 'मेडिकल स्टोर', code: 'M' },
  { id: 'BANK', en: 'Banks', hi: 'बैंक', code: 'B' },
  { id: 'SALON', en: 'Salons & Barbers', hi: 'सैलून और नाई', code: 'S' },
  { id: 'RESTAURANT', en: 'Restaurants & Cafes', hi: 'रेस्तरां और कैफे', code: 'R' },
  { id: 'GOVERNMENT', en: 'Govt Offices', hi: 'सरकारी कार्यालय', code: 'G' },
  { id: 'LAB', en: 'Diagnostic Labs', hi: 'जांच प्रयोगशाला', code: 'L' },
  { id: 'VEHICLE', en: 'Vehicle Service', hi: 'वाहन सेवा केंद्र', code: 'V' },
  { id: 'MOBILE_REPAIR', en: 'Mobile Repair', hi: 'मोबाइल रिपेयर', code: 'P' },
  { id: 'SHOPPING', en: 'Shopping Stores', hi: 'शॉपिंग स्टोर', code: 'K' },
  { id: 'OTHER', en: 'Other Services', hi: 'अन्य सेवाएं', code: 'T' },
];

function catCode(catId: string): string {
  return CATEGORIES.find((c) => c.id === catId)?.code || 'T';
}

function formatToken(catId: string, num: number): string {
  return num > 0 ? `${catCode(catId)}-${String(num).padStart(3, '0')}` : '--';
}

function speakToken(tokenCode: string, counter: number, isHindi: boolean) {
  if (!('speechSynthesis' in window)) return;
  const spoken = tokenCode.replace('-', ' ').split('').join(' ');
  const text = isHindi
    ? `टोकन नंबर ${spoken}, कृपया काउंटर ${counter} पर पधारें।`
    : `Token number ${spoken}, please proceed to counter ${counter}.`;
  const utter = new SpeechSynthesisUtterance(text);
  utter.lang = isHindi ? 'hi-IN' : 'en-IN';
  window.speechSynthesis.cancel();
  window.speechSynthesis.speak(utter);
}

function DeterministicQrSvg({ payload }: { payload: string }) {
  const size = 21;
  const cells = useMemo(() => {
    const grid = Array.from({ length: size }, () => Array(size).fill(false));
    const drawFinder = (r0: number, c0: number) => {
      for (let r = 0; r < 7; r++) {
        for (let c = 0; c < 7; c++) {
          const border = r === 0 || r === 6 || c === 0 || c === 6;
          const center = r >= 2 && r <= 4 && c >= 2 && c <= 4;
          grid[r0 + r][c0 + c] = border || center;
        }
      }
    };
    drawFinder(0, 0);
    drawFinder(0, size - 7);
    drawFinder(size - 7, 0);

    let hash = 2166136261;
    for (let i = 0; i < payload.length; i++) {
      hash ^= payload.charCodeAt(i);
      hash = Math.imul(hash, 16777619);
    }
    for (let r = 0; r < size; r++) {
      for (let c = 0; c < size; c++) {
        const inFinder = (r < 8 && c < 8) || (r < 8 && c >= size - 8) || (r >= size - 8 && c < 8);
        if (!inFinder) {
          hash ^= (r * 31 + c * 17);
          hash = Math.imul(hash, 16777619);
          grid[r][c] = (hash & 1) === 1;
        }
      }
    }
    return grid;
  }, [payload]);

  return (
    <svg width="188" height="188" viewBox={`0 0 ${size + 2} ${size + 2}`} style={{ background: '#fff', borderRadius: 12 }}>
      {cells.map((row, r) =>
        row.map((on, c) =>
          on ? <rect key={`${r}-${c}`} x={c + 1} y={r + 1} width="1" height="1" fill="#0B1E3D" /> : null,
        ),
      )}
    </svg>
  );
}

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [role, setRole] = useState<Role>('customer');
  const [isHindi, setIsHindi] = useState(false);
  const [dark, setDark] = useState(false);
  const [elderly, setElderly] = useState(false);
  const [search, setSearch] = useState('');
  const [selectedCat, setSelectedCat] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);
  const [qrToken, setQrToken] = useState<QueueToken | null>(null);

  const [approvedBiz, setApprovedBiz] = useState<Business[]>([]);
  const [ownedBiz, setOwnedBiz] = useState<Business[]>([]);
  const [allBizAdmin, setAllBizAdmin] = useState<Business[]>([]);
  const [customerTokens, setCustomerTokens] = useState<QueueToken[]>([]);
  const [ownerTokens, setOwnerTokens] = useState<QueueToken[]>([]);
  const [reports, setReports] = useState<Report[]>([]);
  const [bookingBiz, setBookingBiz] = useState<Business | null>(null);
  const [slotLabel, setSlotLabel] = useState('Today • Next Available');
  const [queueType, setQueueType] = useState<'NORMAL' | 'SENIOR_ACCESSIBILITY'>('NORMAL');

  // Business registration form
  const [bizForm, setBizForm] = useState({
    name: '',
    category: 'HOSPITAL',
    city: 'Bengaluru',
    area: '',
    address: '',
    phone: '+91 ',
    openHours: '9:00 AM - 8:00 PM',
  });

  const isAdmin = Boolean(user?.email && user.email.toLowerCase() === BOOTSTRAPPED_ADMIN_EMAIL && user.emailVerified);

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3200);
  };

  useEffect(() => {
    if (!auth) return;
    return onAuthStateChanged(auth, async (u) => {
      setUser(u);
      if (u && db) {
        await setDoc(
          doc(db, 'users', u.uid),
          {
            userId: u.uid,
            displayName: u.displayName || 'SmartToken User',
            phone: '',
            preferredLanguage: isHindi ? 'hi' : 'en',
            elderlyMode: elderly,
            darkMode: dark,
            favoriteBusinessIds: [],
            role: 'customer',
            suspended: false,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          },
          { merge: true },
        ).catch(() => {});
      }
    });
  }, []);

  useEffect(() => {
    if (!user || !db) return;
    const unsubs: (() => void)[] = [];

    unsubs.push(
      onSnapshot(
        query(collection(db, 'businesses'), where('approvalStatus', '==', 'APPROVED')),
        (snap) => setApprovedBiz(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<Business, 'id'>) }))),
      ),
    );
    unsubs.push(
      onSnapshot(
        query(collection(db, 'businesses'), where('ownerId', '==', user.uid)),
        (snap) => setOwnedBiz(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<Business, 'id'>) }))),
      ),
    );
    unsubs.push(
      onSnapshot(
        query(collection(db, 'tokens'), where('customerId', '==', user.uid)),
        (snap) => setCustomerTokens(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<QueueToken, 'id'>) }))),
      ),
    );
    unsubs.push(
      onSnapshot(
        query(collection(db, 'tokens'), where('businessOwnerId', '==', user.uid)),
        (snap) => setOwnerTokens(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<QueueToken, 'id'>) }))),
      ),
    );

    if (isAdmin) {
      unsubs.push(
        onSnapshot(collection(db, 'businesses'), (snap) =>
          setAllBizAdmin(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<Business, 'id'>) }))),
        ),
      );
      unsubs.push(
        onSnapshot(collection(db, 'reports'), (snap) =>
          setReports(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<Report, 'id'>) }))),
        ),
      );
    }

    return () => unsubs.forEach((fn) => fn());
  }, [user, isAdmin]);

  const handleBookToken = async (biz: Business) => {
    if (!user || !db) return;
    const hasActive = customerTokens.some(
      (t) => t.businessId === biz.id && (t.status === 'WAITING' || t.status === 'SERVING'),
    );
    if (hasActive) {
      showToast(isHindi ? 'आपका पहले से सक्रिय टोकन है।' : `You already have an active token at ${biz.name}.`);
      return;
    }

    const tokenId = `tok_${crypto.randomUUID().replace(/-/g, '').slice(0, 16)}`;
    try {
      await runTransaction(db, async (tx) => {
        const bizRef = doc(db, 'businesses', biz.id);
        const snap = await tx.get(bizRef);
        const lastIssued = Number(snap.data()?.lastIssuedTokenNumber || 0);
        const current = Number(snap.data()?.currentTokenNumber || 0);
        const limit = Number(snap.data()?.dailyTokenLimit || 80);
        const avg = Number(snap.data()?.avgServiceMinutes || 10);
        const counters = Math.max(1, Number(snap.data()?.countersCount || 1));
        if (lastIssued >= limit) throw new Error('Daily token limit reached');
        const nextNum = lastIssued + 1;
        const ahead = Math.max(0, nextNum - current - 1);
        const estWait = Math.min(600, Math.floor((ahead * avg) / counters));
        const prefix = queueType === 'SENIOR_ACCESSIBILITY' ? 'P' : catCode(biz.category);
        const code = `${prefix}-${String(nextNum).padStart(3, '0')}`;

        tx.update(bizRef, { lastIssuedTokenNumber: nextNum, updatedAt: serverTimestamp() });
        tx.set(doc(db, 'tokens', tokenId), {
          customerId: user.uid,
          customerLabel: user.displayName || 'Customer',
          businessId: biz.id,
          businessName: biz.name,
          businessOwnerId: biz.ownerId,
          businessCategory: biz.category,
          serviceId: 'default_svc',
          serviceName: 'General Service',
          priceInr: 0,
          tokenNumber: nextNum,
          tokenCode: code,
          slotLabel,
          queueType,
          counterNumber: ((nextNum - 1) % counters) + 1,
          status: 'WAITING',
          paymentStatus: 'PAY_AT_COUNTER',
          estimatedWaitMinutes: estWait,
          notes: '',
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      });
      setBookingBiz(null);
      showToast(isHindi ? 'डिजिटल टोकन बुक हो गया!' : 'Digital token booked successfully!');
    } catch (e: unknown) {
      showToast(e instanceof Error ? e.message : 'Booking failed');
    }
  };

  const handleRegisterBiz = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user || !db || bizForm.name.trim().length < 2) return;
    const id = `biz_${crypto.randomUUID().replace(/-/g, '').slice(0, 16)}`;
    try {
      await setDoc(doc(db, 'businesses', id), {
        ownerId: user.uid,
        name: bizForm.name.trim(),
        category: bizForm.category,
        city: bizForm.city.trim() || 'Bengaluru',
        area: bizForm.area.trim() || 'Central',
        address: bizForm.address.trim() || `${bizForm.area}, ${bizForm.city}`,
        businessPhone: bizForm.phone.trim() || '+91 80-0000-0000',
        openHours: bizForm.openHours.trim() || '9:00 AM - 8:00 PM',
        description: 'SmartToken 360 digital queue branch',
        branchName: 'Main Branch',
        imageKey: bizForm.category === 'BANK' ? 'bank' : bizForm.category === 'SALON' ? 'salon' : 'hospital',
        dailyTokenLimit: 100,
        avgServiceMinutes: 10,
        countersCount: 2,
        currentTokenNumber: 0,
        lastIssuedTokenNumber: 0,
        queueStatus: 'OPEN',
        announcement: '',
        approvalStatus: isAdmin ? 'APPROVED' : 'PENDING',
        ratingAvg: 4.7,
        ratingCount: 0,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      setBizForm({ ...bizForm, name: '', area: '', address: '' });
      showToast(isAdmin ? 'Business created & approved!' : 'Submitted for Super Admin approval!');
    } catch (err: unknown) {
      showToast(err instanceof Error ? err.message : 'Registration failed');
    }
  };

  const handleCallNext = async (biz: Business) => {
    if (!db) return;
    const next = ownerTokens
      .filter((t) => t.businessId === biz.id && t.status === 'WAITING')
      .sort((a, b) => a.tokenNumber - b.tokenNumber)[0];
    if (!next) {
      showToast('No waiting tokens in queue');
      return;
    }
    await updateDoc(doc(db, 'tokens', next.id), {
      status: 'SERVING',
      estimatedWaitMinutes: 0,
      updatedAt: serverTimestamp(),
    });
    await updateDoc(doc(db, 'businesses', biz.id), {
      currentTokenNumber: next.tokenNumber,
      updatedAt: serverTimestamp(),
    });
    speakToken(next.tokenCode, next.counterNumber, isHindi);
    showToast(`Now serving ${next.tokenCode}`);
  };

  const filteredBiz = approvedBiz.filter((b) => {
    const matchCat = !selectedCat || b.category === selectedCat;
    const q = search.trim().toLowerCase();
    const matchQ = !q || b.name.toLowerCase().includes(q) || b.city.toLowerCase().includes(q) || b.area.toLowerCase().includes(q);
    return matchCat && matchQ;
  });

  const rootClass = `app-shell ${dark ? 'dark' : ''} ${elderly ? 'elderly' : ''}`;

  if (!isFirebaseConfigured) {
    return (
      <div className={rootClass}>
        <div className="container" style={{ maxWidth: 640, paddingTop: 64 }}>
          <div className="card">
            <div className="brand-row" style={{ marginBottom: 14 }}>
              <div className="brand-badge">ST</div>
              <div>
                <h1 className="brand">SmartToken 360 (Web PWA)</h1>
                <div className="muted">Book Your Turn. Skip The Line. Save Your Time.</div>
              </div>
            </div>
            <p>
              To connect this Web app to the same live Cloud Firestore backend as your Android app,
              copy <code>web/.env.example</code> to <code>web/.env</code> and add your Firebase Web
              app keys from project <strong>gen-lang-client-0525468890</strong>.
            </p>
            <p className="muted">
              Shared Database ID:{' '}
              <code>ai-studio-android-smarttok-9409ecd9-aae7-4c16-a7ad-2ae1fd7daf28</code>
            </p>
          </div>
        </div>
      </div>
    );
  }

  if (!user) {
    return (
      <div className={rootClass}>
        <div className="container" style={{ maxWidth: 520, paddingTop: 60, textAlign: 'center' }}>
          <div className="hero">
            <div className="brand-badge" style={{ margin: '0 auto 14px', width: 58, height: 58, fontSize: 22 }}>
              ST
            </div>
            <h1>SmartToken 360</h1>
            <p style={{ opacity: 0.92 }}>
              {isHindi
                ? 'अपनी बारी बुक करें। लाइन छोड़ें। समय बचाएं।'
                : 'Book Your Turn. Skip The Line. Save Your Time.'}
            </p>
            <button
              className="btn"
              style={{ background: '#fff', color: '#0B57D0', marginTop: 14, padding: '12px 24px' }}
              onClick={() => auth && signInWithPopup(auth, googleProvider)}
            >
              {isHindi ? 'Google से साइन इन करें' : 'Sign in with Google'}
            </button>
          </div>
          <div className="row" style={{ justifyContent: 'center' }}>
            <button className="chip" onClick={() => setIsHindi((v) => !v)}>
              <Translate size={16} /> {isHindi ? 'English' : 'हिन्दी'}
            </button>
            <button className="chip" onClick={() => setElderly((v) => !v)}>
              <Accessibility size={16} /> {isHindi ? 'बड़ा फ़ॉन्ट' : 'Elderly Mode'}
            </button>
            <button className="chip" onClick={() => setDark((v) => !v)}>
              {dark ? <Sun size={16} /> : <Moon size={16} />} {dark ? 'Light' : 'Dark'}
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className={rootClass}>
      <header className="topbar no-print">
        <div className="brand-row">
          <div className="brand-badge">ST</div>
          <div>
            <div className="brand" style={{ fontWeight: 800, color: 'var(--primary)' }}>SmartToken 360</div>
            <div className="muted">{user.displayName}</div>
          </div>
        </div>
        <div className="row">
          <button className={`chip ${role === 'customer' ? 'active' : ''}`} onClick={() => setRole('customer')}>
            <Ticket size={15} /> {isHindi ? 'ग्राहक' : 'Customer'}
          </button>
          <button className={`chip ${role === 'owner' ? 'active' : ''}`} onClick={() => setRole('owner')}>
            <Store size={15} /> {isHindi ? 'व्यवसाय' : 'Business'}
          </button>
          <button className={`chip ${role === 'admin' ? 'active' : ''}`} onClick={() => setRole('admin')}>
            <ShieldCheck size={15} /> {isHindi ? 'एडमिन' : 'Admin'}
          </button>
          <button className="chip" onClick={() => setIsHindi((v) => !v)}>
            <Translate size={15} /> {isHindi ? 'EN' : 'हिन्दी'}
          </button>
          <button className="chip" onClick={() => setElderly((v) => !v)} title="Elderly Large Text">
            <Accessibility size={15} />
          </button>
          <button className="chip" onClick={() => setDark((v) => !v)} title="Dark Mode">
            {dark ? <Sun size={15} /> : <Moon size={15} />}
          </button>
          <button className="btn btn-outline" onClick={() => auth && signOut(auth)}>
            {isHindi ? 'साइन आउट' : 'Sign Out'}
          </button>
        </div>
      </header>

      <main className="container">
        <div className="disclaimer">
          {isHindi
            ? 'प्रतीक्षा समय वास्तविक सेवा गति पर आधारित अनुमान है, गारंटी नहीं।'
            : 'Wait times shown across SmartToken 360 are live estimates based on service history, not guarantees.'}
        </div>

        {role === 'customer' && (
          <>
            <div className="hero">
              <h2>{isHindi ? 'लाइन में न लगें, सीधे अपनी बारी पर पहुंचें।' : 'Skip the line. Arrive right on time.'}</h2>
              <p style={{ margin: '8px 0 0', opacity: 0.9 }}>
                {isHindi ? 'अस्पताल, बैंक, सैलून और सरकारी कार्यालयों के लिए लाइव डिजिटल टोकन।' : 'Real-time digital tokens synced seamlessly between Web & Android.'}
              </p>
            </div>

            {customerTokens.filter((t) => t.status === 'WAITING' || t.status === 'SERVING').length > 0 && (
              <section style={{ marginBottom: 22 }}>
                <h3 style={{ marginBottom: 10 }}>{isHindi ? 'आपके सक्रिय टोकन' : 'Your Digital Waiting Room'}</h3>
                <div className="grid-cards">
                  {customerTokens
                    .filter((t) => t.status === 'WAITING' || t.status === 'SERVING')
                    .map((tok) => (
                      <div className="card" key={tok.id}>
                        <div className="between">
                          <strong>{tok.businessName}</strong>
                          <span className={`badge ${tok.status === 'SERVING' ? 'badge-green' : 'badge-blue'}`}>{tok.status}</span>
                        </div>
                        <div style={{ fontSize: 34, fontWeight: 800, color: 'var(--primary)', margin: '8px 0' }}>
                          {tok.tokenCode}
                        </div>
                        <div className="muted">
                          Counter {tok.counterNumber} • {tok.slotLabel} • ~{tok.estimatedWaitMinutes} min est.
                        </div>
                        <div className="row no-print" style={{ marginTop: 12 }}>
                          <button className="btn btn-outline" onClick={() => setQrToken(tok)}><QrCode size={15} /> QR</button>
                          <button className="btn btn-outline" onClick={() => window.print()}><Printer size={15} /> PDF</button>
                          <button className="btn btn-outline" onClick={() => speakToken(tok.tokenCode, tok.counterNumber, isHindi)}>
                            <Volume2 size={15} />
                          </button>
                          <a
                            className="btn btn-outline"
                            style={{ textDecoration: 'none' }}
                            href={`https://wa.me/?text=${encodeURIComponent(`SmartToken 360: ${tok.tokenCode} at ${tok.businessName}, Counter ${tok.counterNumber}`)}`}
                            target="_blank"
                            rel="noreferrer"
                          >
                            <Share2 size={15} />
                          </a>
                          {tok.status === 'WAITING' && (
                            <button
                              className="btn btn-danger"
                              onClick={() =>
                                db &&
                                updateDoc(doc(db, 'tokens', tok.id), {
                                  status: 'CANCELLED',
                                  updatedAt: serverTimestamp(),
                                })
                              }
                            >
                              {isHindi ? 'रद्द करें' : 'Cancel'}
                            </button>
                          )}
                        </div>
                      </div>
                    ))}
                </div>
              </section>
            )}

            <div className="row" style={{ marginBottom: 12 }}>
              <div style={{ position: 'relative', flex: '1 1 260px' }}>
                <Search size={16} style={{ position: 'absolute', left: 12, top: 13, color: 'var(--muted)' }} />
                <input
                  className="input"
                  style={{ paddingLeft: 36 }}
                  placeholder={isHindi ? 'नाम, शहर या क्षेत्र खोजें...' : 'Search name, city, or area...'}
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                />
              </div>
            </div>

            <div className="row" style={{ marginBottom: 18 }}>
              <button className={`chip ${!selectedCat ? 'active' : ''}`} onClick={() => setSelectedCat(null)}>
                {isHindi ? 'सभी' : 'All'}
              </button>
              {CATEGORIES.map((c) => (
                <button
                  key={c.id}
                  className={`chip ${selectedCat === c.id ? 'active' : ''}`}
                  onClick={() => setSelectedCat(selectedCat === c.id ? null : c.id)}
                >
                  {isHindi ? c.hi : c.en}
                </button>
              ))}
            </div>

            <div className="grid-cards">
              {filteredBiz.map((biz) => {
                const ahead = Math.max(0, biz.lastIssuedTokenNumber - biz.currentTokenNumber);
                const est = Math.floor((ahead * biz.avgServiceMinutes) / Math.max(1, biz.countersCount));
                return (
                  <div className="card" key={biz.id}>
                    <div className="between">
                      <span className={`badge ${biz.queueStatus === 'OPEN' ? 'badge-green' : 'badge-amber'}`}>
                        {biz.queueStatus}
                      </span>
                      <span className="muted">★ {Number(biz.ratingAvg || 4.5).toFixed(1)}</span>
                    </div>
                    <h3 style={{ marginTop: 8 }}>{biz.name}</h3>
                    <div className="muted">{biz.area}, {biz.city} • {biz.openHours}</div>
                    <div className="stat-strip">
                      <div>
                        <strong style={{ color: 'var(--green)' }}>{formatToken(biz.category, biz.currentTokenNumber)}</strong>
                        <div className="muted">{isHindi ? 'अभी' : 'Serving'}</div>
                      </div>
                      <div>
                        <strong style={{ color: 'var(--primary)' }}>{ahead}</strong>
                        <div className="muted">{isHindi ? 'आगे' : 'Ahead'}</div>
                      </div>
                      <div>
                        <strong style={{ color: 'var(--amber)' }}>~{est}m</strong>
                        <div className="muted">{isHindi ? 'अनुमान' : 'Est.'}</div>
                      </div>
                    </div>
                    <button
                      className="btn"
                      style={{ width: '100%', justifyContent: 'center', marginTop: 12 }}
                      disabled={biz.queueStatus !== 'OPEN'}
                      onClick={() => setBookingBiz(biz)}
                    >
                      {isHindi ? 'टोकन बुक करें' : 'Book Digital Token'}
                    </button>
                  </div>
                );
              })}
            </div>
          </>
        )}

        {role === 'owner' && (
          <div style={{ display: 'grid', gap: 18 }}>
            <div className="grid-cards">
              {ownedBiz.map((biz) => {
                const waiting = ownerTokens.filter((t) => t.businessId === biz.id && t.status === 'WAITING');
                return (
                  <div className="card" key={biz.id}>
                    <div className="between">
                      <h3>{biz.name}</h3>
                      <span className={`badge ${biz.approvalStatus === 'APPROVED' ? 'badge-green' : 'badge-amber'}`}>
                        {biz.approvalStatus}
                      </span>
                    </div>
                    <div className="muted">{biz.area}, {biz.city} • {waiting.length} waiting</div>
                    <div className="row" style={{ marginTop: 12 }}>
                      <button className="btn" onClick={() => handleCallNext(biz)}>
                        <Play size={15} /> {isHindi ? 'अगला बुलाएं' : 'Call Next'}
                      </button>
                      <button
                        className="btn btn-outline"
                        onClick={() =>
                          db &&
                          updateDoc(doc(db, 'businesses', biz.id), {
                            queueStatus: biz.queueStatus === 'OPEN' ? 'PAUSED' : 'OPEN',
                            updatedAt: serverTimestamp(),
                          })
                        }
                      >
                        {biz.queueStatus === 'OPEN' ? 'Pause' : 'Resume'}
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>

            <form className="card" onSubmit={handleRegisterBiz} style={{ display: 'grid', gap: 10 }}>
              <h3>{isHindi ? 'नया व्यवसाय पंजीकृत करें' : 'Register New Business / Branch'}</h3>
              <div className="grid-cards">
                <input className="input" placeholder="Business Name *" required value={bizForm.name} onChange={(e) => setBizForm({ ...bizForm, name: e.target.value })} />
                <select className="select" value={bizForm.category} onChange={(e) => setBizForm({ ...bizForm, category: e.target.value })}>
                  {CATEGORIES.map((c) => <option key={c.id} value={c.id}>{isHindi ? c.hi : c.en}</option>)}
                </select>
                <input className="input" placeholder="City" value={bizForm.city} onChange={(e) => setBizForm({ ...bizForm, city: e.target.value })} />
                <input className="input" placeholder="Area *" required value={bizForm.area} onChange={(e) => setBizForm({ ...bizForm, area: e.target.value })} />
                <input className="input" placeholder="Full Address *" required value={bizForm.address} onChange={(e) => setBizForm({ ...bizForm, address: e.target.value })} />
                <input className="input" placeholder="Opening Hours" value={bizForm.openHours} onChange={(e) => setBizForm({ ...bizForm, openHours: e.target.value })} />
              </div>
              <button className="btn" type="submit" style={{ justifySelf: 'start' }}>
                {isHindi ? 'पंजीकृत करें' : 'Register Business'}
              </button>
            </form>
          </div>
        )}

        {role === 'admin' && (
          !isAdmin ? (
            <div className="card" style={{ textAlign: 'center', padding: 36 }}>
              <ShieldCheck size={40} color="var(--primary)" />
              <h3 style={{ marginTop: 10 }}>{isHindi ? 'सुपर एडमिन पहुँच सीमित है' : 'Super Admin Access Required'}</h3>
              <p className="muted">Sign in with verified account {BOOTSTRAPPED_ADMIN_EMAIL} to moderate businesses and complaints.</p>
            </div>
          ) : (
            <div style={{ display: 'grid', gap: 18 }}>
              <div className="kpi-grid">
                <div className="card"><div className="muted">Registered Businesses</div><h2>{allBizAdmin.length}</h2></div>
                <div className="card"><div className="muted">Pending Approvals</div><h2>{allBizAdmin.filter((b) => b.approvalStatus === 'PENDING').length}</h2></div>
                <div className="card"><div className="muted">Open Complaints</div><h2>{reports.filter((r) => r.status !== 'RESOLVED').length}</h2></div>
              </div>
              <div className="grid-cards">
                {allBizAdmin.map((biz) => (
                  <div className="card" key={biz.id}>
                    <div className="between">
                      <strong>{biz.name}</strong>
                      <span className={`badge ${biz.approvalStatus === 'APPROVED' ? 'badge-green' : 'badge-amber'}`}>{biz.approvalStatus}</span>
                    </div>
                    <div className="muted">{biz.category} • {biz.city}</div>
                    <div className="row" style={{ marginTop: 10 }}>
                      <button
                        className="btn"
                        onClick={() =>
                          db && updateDoc(doc(db, 'businesses', biz.id), { approvalStatus: 'APPROVED', updatedAt: serverTimestamp() })
                        }
                      >
                        <CheckCircle size={15} /> Approve
                      </button>
                      <button
                        className="btn btn-danger"
                        onClick={() =>
                          db && updateDoc(doc(db, 'businesses', biz.id), { approvalStatus: 'SUSPENDED', updatedAt: serverTimestamp() })
                        }
                      >
                        Suspend
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )
        )}
      </main>

      {bookingBiz && (
        <div className="modal-backdrop" onClick={() => setBookingBiz(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="between" style={{ marginBottom: 12 }}>
              <h3>{bookingBiz.name}</h3>
              <button className="chip" onClick={() => setBookingBiz(null)}><X size={16} /></button>
            </div>
            <label className="muted">Select Time Slot</label>
            <select className="select" style={{ margin: '6px 0 12px' }} value={slotLabel} onChange={(e) => setSlotLabel(e.target.value)}>
              <option>Today • Next Available</option>
              <option>Today • 11:30 AM</option>
              <option>Today • 2:00 PM</option>
              <option>Today • 5:00 PM</option>
              <option>Tomorrow • 10:00 AM</option>
            </select>
            <label className="muted">Queue Priority</label>
            <div className="row" style={{ margin: '6px 0 16px' }}>
              <button type="button" className={`chip ${queueType === 'NORMAL' ? 'active' : ''}`} onClick={() => setQueueType('NORMAL')}>Standard</button>
              <button type="button" className={`chip ${queueType === 'SENIOR_ACCESSIBILITY' ? 'active' : ''}`} onClick={() => setQueueType('SENIOR_ACCESSIBILITY')}>Senior / Accessibility</button>
            </div>
            <button className="btn" style={{ width: '100%', justifyContent: 'center' }} onClick={() => handleBookToken(bookingBiz)}>
              {isHindi ? 'टोकन पक्का करें' : 'Confirm Digital Token'}
            </button>
          </div>
        </div>
      )}

      {qrToken && (
        <div className="modal-backdrop" onClick={() => setQrToken(null)}>
          <div className="modal" style={{ textAlign: 'center' }} onClick={(e) => e.stopPropagation()}>
            <h3>{qrToken.businessName}</h3>
            <div style={{ margin: '14px auto', display: 'inline-block' }}>
              <DeterministicQrSvg payload={`SMARTTOKEN360|${qrToken.id}|${qrToken.tokenCode}|${qrToken.businessId}`} />
            </div>
            <h1 style={{ color: 'var(--primary)' }}>{qrToken.tokenCode}</h1>
            <p className="muted">Counter {qrToken.counterNumber} • {qrToken.slotLabel}</p>
            <button className="btn" onClick={() => setQrToken(null)}>Close</button>
          </div>
        </div>
      )}

      {toast && (
        <div style={{ position: 'fixed', bottom: 20, left: '50%', transform: 'translateX(-50%)', background: '#0F172A', color: '#fff', padding: '10px 18px', borderRadius: 999, zIndex: 80 }}>
          {toast}
        </div>
      )}
    </div>
  );
}
