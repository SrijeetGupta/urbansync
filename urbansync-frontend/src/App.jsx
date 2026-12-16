import React, { useState, useEffect, useCallback, useRef } from 'react';
import './App.css';
import {
  authApi,
  userApi,
  departmentApi,
  contractorApi,
  grievanceApi,
  getToken,
  clearToken,
} from './api/client';
import AuthPage from './components/Auth/AuthPage';
import LodgeGrievance from './components/Grievance/LodgeGrievance';
import ViewStatus from './components/Tracking/ViewStatus';
import DeptDashboard from './components/Department/DeptDashboard';
import PublicInfoPages from './components/Public/PublicInfoPages';
import UserDashboard from './components/Dashboards/UserDashboard';
import AdminDashboard from './components/Admin/AdminDashboard';

const URBANSYNC_LOGO_SRC = '/UrbanSyncIMG.jpg';

const VALID_TABS = new Set([
  'home',
  'auth',
  'lodge',
  'status',
  'dashboard',
  'contractors',
  'departments',
  'officers',
  'faqs',
]);

function parseHashRoute() {
  const rawHash = (window.location.hash || '').replace(/^#/, '');
  if (!rawHash) {
    return { tab: 'home', trackId: '' };
  }
  const [tabPart, queryPart] = rawHash.split('?');
  const tab = VALID_TABS.has(tabPart) ? tabPart : 'home';
  const params = new URLSearchParams(queryPart || '');
  const trackId = params.get('id') || '';
  return { tab, trackId };
}

function buildHashUrl(tab, trackId = '') {
  if (tab === 'status' && trackId) {
    return `#status?id=${encodeURIComponent(trackId)}`;
  }
  return `#${tab}`;
}

const carouselSlides = [
  {
    id: 1,
    image:
      'https://images.unsplash.com/photo-1515162816999-a0c47dc192f7?auto=format&fit=crop&w=1600&q=80',
    title: 'REPAIR. RESTORE. RESPOND.',
    subtitle:
      'Welcome to UrbanSync — dedicated to rapid pothole detection, reporting, and road restoration across the city.',
  },
  {
    id: 2,
    image:
      'https://images.unsplash.com/photo-1541888946425-d81bb19240f5?auto=format&fit=crop&w=1600&q=80',
    title: 'REPORT POTHOLES IN SECONDS',
    subtitle:
      'Upload pothole photos, pinpoint road locations, and generate a unique Grievance ID instantly.',
  },
  {
    id: 3,
    image:
      'https://images.unsplash.com/photo-1449824913935-59a10b8d2000?auto=format&fit=crop&w=1600&q=80',
    title: 'REAL-TIME TRACKING & PROOF',
    subtitle:
      'Track contractor assignment and view verified on-site repair photographs upon resolution.',
  },
];

function App() {
  const initialRoute = parseHashRoute();

  const [activeTab, setActiveTab] = useState(initialRoute.tab);
  const [selectedTrackId, setSelectedTrackId] = useState(initialRoute.trackId);
  const [trackNonce, setTrackNonce] = useState(0);
  const [tabHistory, setTabHistory] = useState([]);

  const [feedGrievances, setFeedGrievances] = useState([]);
  const [roleGrievances, setRoleGrievances] = useState([]);
  const [contractors, setContractors] = useState([]);
  const [departments, setDepartments] = useState([]);

  const [currentUser, setCurrentUser] = useState(null);
  const [authChecking, setAuthChecking] = useState(() => Boolean(getToken()));
  const [syncingData, setSyncingData] = useState(false);

  const [currentSlide, setCurrentSlide] = useState(0);
  const [headerTrackId, setHeaderTrackId] = useState('');
  const [cardTrackId, setCardTrackId] = useState('');
  const [language, setLanguage] = useState('English');

  const currentUserRef = useRef(currentUser);
  useEffect(() => {
    currentUserRef.current = currentUser;
  }, [currentUser]);

  const activeTabRef = useRef(activeTab);
  useEffect(() => {
    activeTabRef.current = activeTab;
  }, [activeTab]);

  const navigateTo = useCallback(
    (nextTab, options = {}) => {
      const { trackId = '', replace = false } = options;
      const targetTab = VALID_TABS.has(nextTab) ? nextTab : 'home';
      const prevTab = activeTabRef.current;

      if (prevTab !== targetTab && !replace) {
        setTabHistory((hist) => [
          ...hist,
          { tab: prevTab, trackId: selectedTrackId },
        ]);
      }

      setActiveTab(targetTab);
      activeTabRef.current = targetTab;

      if (targetTab === 'status') {
        if (trackId) {
          setSelectedTrackId(trackId);
        }
        setTrackNonce((n) => n + 1);
      }

      const nextHash = buildHashUrl(
        targetTab,
        targetTab === 'status' ? trackId || selectedTrackId : ''
      );
      if (window.location.hash !== nextHash) {
        if (replace) {
          window.history.replaceState({ tab: targetTab, trackId }, '', nextHash);
        } else {
          window.history.pushState({ tab: targetTab, trackId }, '', nextHash);
        }
      }
    },
    [selectedTrackId]
  );

  const handleGoBack = useCallback(() => {
    if (tabHistory.length > 0) {
      window.history.back();
      return;
    }
    const fallbackTab = currentUserRef.current ? 'dashboard' : 'home';
    navigateTo(fallbackTab, { replace: true });
  }, [tabHistory.length, navigateTo]);

  useEffect(() => {
    if (!window.location.hash) {
      window.history.replaceState(
        { tab: initialRoute.tab, trackId: initialRoute.trackId },
        '',
        buildHashUrl(initialRoute.tab, initialRoute.trackId)
      );
    }

    const handlePopState = () => {
      const route = parseHashRoute();
      setActiveTab(route.tab);
      if (route.trackId) {
        setSelectedTrackId(route.trackId);
      }
      if (route.tab === 'status') {
        setTrackNonce((n) => n + 1);
      }
      setTabHistory((hist) => (hist.length > 0 ? hist.slice(0, -1) : hist));
    };

    window.addEventListener('popstate', handlePopState);
    window.addEventListener('hashchange', handlePopState);
    return () => {
      window.removeEventListener('popstate', handlePopState);
      window.removeEventListener('hashchange', handlePopState);
    };
  }, [initialRoute.tab, initialRoute.trackId]);

  const refreshPublicData = useCallback(async () => {
    try {
      const [feed, depts] = await Promise.all([
        grievanceApi.getPublicFeed(),
        departmentApi.list(),
      ]);
      setFeedGrievances(Array.isArray(feed) ? feed : []);
      setDepartments(Array.isArray(depts) ? depts : []);
    } catch (err) {
      console.error('Failed to load public portal data:', err);
    }
  }, []);

  const refreshRoleData = useCallback(async (user) => {
    if (!user) {
      setRoleGrievances([]);
      setContractors([]);
      return;
    }

    try {
      if (user.role === 'user') {
        const myList = await grievanceApi.getMy();
        setRoleGrievances(Array.isArray(myList) ? myList : []);
      } else if (user.role === 'department') {
        const [allList, contractorList] = await Promise.all([
          grievanceApi.getAll(),
          contractorApi.list(),
        ]);
        setRoleGrievances(Array.isArray(allList) ? allList : []);
        setContractors(Array.isArray(contractorList) ? contractorList : []);
      } else if (user.role === 'admin') {
        const [allList, deptList] = await Promise.all([
          grievanceApi.getAll(),
          departmentApi.list(),
        ]);
        setRoleGrievances(Array.isArray(allList) ? allList : []);
        setDepartments(Array.isArray(deptList) ? deptList : []);
      }
    } catch (err) {
      console.error('Failed to load role data:', err);
      if (err.status === 401) {
        clearToken();
        setCurrentUser(null);
        setRoleGrievances([]);
        setContractors([]);
      }
    }
  }, []);

  const refreshAllFresh = useCallback(async () => {
    setSyncingData(true);
    try {
      await Promise.all([
        refreshPublicData(),
        refreshRoleData(currentUserRef.current),
      ]);
    } finally {
      setSyncingData(false);
    }
  }, [refreshPublicData, refreshRoleData]);

  // Initial session restore + public data load
  useEffect(() => {
    [
      'urbansync_users',
      'urbansync_grievances',
      'urbansync_contractors',
      'urbansync_departments',
    ].forEach((k) => localStorage.removeItem(k));

    refreshPublicData();

    const token = getToken();
    if (token) {
      authApi
        .me()
        .then((user) => {
          setCurrentUser(user);
          return refreshRoleData(user);
        })
        .catch(() => {
          clearToken();
          setCurrentUser(null);
        })
        .finally(() => {
          setAuthChecking(false);
        });
    } else {
      setAuthChecking(false);
    }
  }, [refreshPublicData, refreshRoleData]);

  // Re-fetch fresh data whenever navigating between tabs or returning focus to browser tab
  useEffect(() => {
    if (authChecking) return;
    refreshPublicData();
    if (currentUserRef.current) {
      refreshRoleData(currentUserRef.current);
    }
  }, [activeTab, authChecking, refreshPublicData, refreshRoleData]);

  useEffect(() => {
    const handleFocus = () => {
      refreshPublicData();
      if (currentUserRef.current) {
        refreshRoleData(currentUserRef.current);
      }
    };
    window.addEventListener('focus', handleFocus);
    return () => window.removeEventListener('focus', handleFocus);
  }, [refreshPublicData, refreshRoleData]);

  useEffect(() => {
    const timer = setInterval(() => {
      setCurrentSlide((prev) => (prev + 1) % carouselSlides.length);
    }, 5000);
    return () => clearInterval(timer);
  }, []);

  const handleNextSlide = () => {
    setCurrentSlide((prev) => (prev + 1) % carouselSlides.length);
  };

  const handlePrevSlide = () => {
    setCurrentSlide((prev) =>
      prev === 0 ? carouselSlides.length - 1 : prev - 1
    );
  };

  const handleTrackSubmit = (e, idValue) => {
    e.preventDefault();
    if (!idValue.trim()) {
      alert('Please enter a valid Grievance ID.');
      return;
    }
    navigateTo('status', { trackId: idValue.trim() });
  };

  const handleLoginSuccess = async (matchedUser) => {
    setCurrentUser(matchedUser);
    currentUserRef.current = matchedUser;
    navigateTo('dashboard');
    await Promise.all([refreshRoleData(matchedUser), refreshPublicData()]);
  };

  const handleUpdateProfile = async (profilePayload) => {
    const updatedUser = await userApi.updateProfile(profilePayload);
    setCurrentUser(updatedUser);
    currentUserRef.current = updatedUser;
    return updatedUser;
  };

  const handleAddGrievance = async (formData) => {
    const created = await grievanceApi.createMultipart(formData);
    await Promise.all([
      refreshRoleData(currentUserRef.current),
      refreshPublicData(),
    ]);
    return created;
  };

  const handleGrievanceMutated = async (updated) => {
    setRoleGrievances((prev) =>
      prev.map((g) => (g.id === updated.id ? updated : g))
    );
    await Promise.all([
      refreshRoleData(currentUserRef.current),
      refreshPublicData(),
    ]);
  };

  const handleAddContractor = async (payload) => {
    const created = await contractorApi.create(payload);
    await refreshRoleData(currentUserRef.current);
    return created;
  };

  const handleAddDepartment = async (payload) => {
    const created = await departmentApi.create(payload);
    await Promise.all([
      refreshPublicData(),
      refreshRoleData(currentUserRef.current),
    ]);
    return created;
  };

  const handleDeleteDepartment = async (deptId) => {
    await departmentApi.remove(deptId);
    await Promise.all([
      refreshPublicData(),
      refreshRoleData(currentUserRef.current),
    ]);
  };

  const handleLogout = () => {
    clearToken();
    setCurrentUser(null);
    currentUserRef.current = null;
    setRoleGrievances([]);
    setContractors([]);
    setTabHistory([]);
    navigateTo('home', { replace: true });
  };

  const isDeptUser = currentUser && currentUser.role === 'department';
  const isAdminUser = currentUser && currentUser.role === 'admin';

  return (
    <div className="app-container">
      {/* 1. Top Utility Bar */}
      <div className="top-utility-bar">
        <div className="container utility-content">
          <div className="utility-links">
            <button
              type="button"
              className="lang-toggle"
              onClick={() =>
                setLanguage(language === 'English' ? 'हिन्दी' : 'English')
              }
            >
              🌐 {language === 'English' ? 'English / हिन्दी' : 'हिन्दी / English'}
            </button>
          </div>
        </div>
      </div>

      {/* 2. Main White Header */}
      <header className="main-header">
        <div className="container header-content">
          <div
            className="brand-group"
            style={{ cursor: 'pointer' }}
            onClick={() => navigateTo('home')}
          >
            <img
              src={URBANSYNC_LOGO_SRC}
              alt="UrbanSync Public Grievance Portal Logo"
              className="brand-logo"
            />
            <div className="brand-text">
              <h1>UrbanSync</h1>
              <p>One Step Grievance Portal</p>
            </div>
          </div>

          <div className="header-actions">
            {!isDeptUser && !isAdminUser && (
              <form
                className="quick-search-form"
                onSubmit={(e) => handleTrackSubmit(e, headerTrackId)}
              >
                <input
                  type="text"
                  placeholder="Track Grievance ID..."
                  value={headerTrackId}
                  onChange={(e) => setHeaderTrackId(e.target.value)}
                  aria-label="Track Grievance ID"
                />
                <button type="submit" aria-label="Search">
                  🔍
                </button>
              </form>
            )}

            {currentUser ? (
              <div className="logged-in-badge">
                <button
                  type="button"
                  className="user-pill"
                  onClick={() => navigateTo('dashboard')}
                  title="Open Role Dashboard"
                >
                  {currentUser.name}
                </button>
                <button
                  type="button"
                  className="btn-logout"
                  onClick={handleLogout}
                >
                  LOGOUT
                </button>
              </div>
            ) : (
              <button
                type="button"
                className="btn-login"
                onClick={() => navigateTo('auth')}
              >
                LOGIN / REGISTER
              </button>
            )}
          </div>
        </div>
      </header>

      {/* 3. Primary Navy Navigation Bar */}
      <nav className="main-navbar">
        <div className="container">
          <ul className="nav-list">
            <li>
              <a
                href="#home"
                className={activeTab === 'home' ? 'active' : ''}
                onClick={(e) => {
                  e.preventDefault();
                  navigateTo('home');
                }}
              >
                HOME
              </a>
            </li>

            {currentUser && (
              <li>
                <a
                  href="#dashboard"
                  className={activeTab === 'dashboard' ? 'active' : ''}
                  onClick={(e) => {
                    e.preventDefault();
                    navigateTo('dashboard');
                  }}
                >
                  {currentUser.role === 'user'
                    ? 'MY DASHBOARD'
                    : currentUser.role === 'department'
                    ? 'DEPT WORKBENCH'
                    : 'ADMIN PANEL'}
                </a>
              </li>
            )}

            {isDeptUser && (
              <li>
                <a
                  href="#contractors"
                  className={activeTab === 'contractors' ? 'active' : ''}
                  onClick={(e) => {
                    e.preventDefault();
                    navigateTo('contractors');
                  }}
                >
                  CONTRACTORS
                </a>
              </li>
            )}

            {!isDeptUser && !isAdminUser && (
              <>
                <li>
                  <a
                    href="#lodge"
                    className={activeTab === 'lodge' ? 'active' : ''}
                    onClick={(e) => {
                      e.preventDefault();
                      navigateTo('lodge');
                    }}
                  >
                    LODGE GRIEVANCE
                  </a>
                </li>
                <li>
                  <a
                    href="#status"
                    className={activeTab === 'status' ? 'active' : ''}
                    onClick={(e) => {
                      e.preventDefault();
                      navigateTo('status');
                    }}
                  >
                    VIEW STATUS
                  </a>
                </li>
              </>
            )}

            {!isAdminUser && (
              <li>
                <a
                  href="#officers"
                  className={activeTab === 'officers' ? 'active' : ''}
                  onClick={(e) => {
                    e.preventDefault();
                    navigateTo('officers');
                  }}
                >
                  NODAL OFFICERS
                </a>
              </li>
            )}

            <li>
              <a
                href="#departments"
                className={activeTab === 'departments' ? 'active' : ''}
                onClick={(e) => {
                  e.preventDefault();
                  navigateTo('departments');
                }}
              >
                DEPARTMENTS
              </a>
            </li>

            {!isDeptUser && !isAdminUser && (
              <li>
                <a
                  href="#faqs"
                  className={activeTab === 'faqs' ? 'active' : ''}
                  onClick={(e) => {
                    e.preventDefault();
                    navigateTo('faqs');
                  }}
                >
                  FAQS
                </a>
              </li>
            )}
          </ul>
        </div>
      </nav>

      {/* Subpage Back & Refresh Bar */}
      {activeTab !== 'home' && (
        <div className="subpage-nav-strip">
          <div className="container subpage-nav-inner">
            <button
              type="button"
              className="btn-nav-back"
              onClick={handleGoBack}
            >
              ← Back
            </button>
            <button
              type="button"
              className="btn-nav-refresh"
              onClick={refreshAllFresh}
              disabled={syncingData}
            >
              {syncingData ? 'Refreshing...' : '↻ Refresh Data'}
            </button>
          </div>
        </div>
      )}

      {/* VIEW: LANDING / HOME PAGE */}
      {activeTab === 'home' && (
        <>
          <section className="hero-carousel">
            <div
              className="carousel-slide"
              style={{
                backgroundImage: `linear-gradient(rgba(19, 41, 75, 0.72), rgba(19, 41, 75, 0.72)), url(${carouselSlides[currentSlide].image})`,
              }}
            >
              <div className="container hero-overlay-content">
                <h2>{carouselSlides[currentSlide].title}</h2>
                <p>{carouselSlides[currentSlide].subtitle}</p>
                <div className="hero-buttons">
                  <button
                    type="button"
                    className="btn-gold"
                    onClick={() =>
                      navigateTo(
                        isDeptUser || isAdminUser ? 'dashboard' : 'lodge'
                      )
                    }
                  >
                    {isDeptUser
                      ? 'OPEN DEPT WORKBENCH'
                      : isAdminUser
                      ? 'OPEN ADMIN PANEL'
                      : 'REPORT A POTHOLE'}
                  </button>
                  {!isDeptUser && !isAdminUser && (
                    <button
                      type="button"
                      className="btn-navy-outline"
                      onClick={() => navigateTo('status')}
                    >
                      VIEW STATUS
                    </button>
                  )}
                </div>
              </div>

              <button
                type="button"
                className="carousel-arrow prev"
                onClick={handlePrevSlide}
                aria-label="Previous slide"
              >
                ❮
              </button>
              <button
                type="button"
                className="carousel-arrow next"
                onClick={handleNextSlide}
                aria-label="Next slide"
              >
                ❯
              </button>

              <div className="carousel-dots">
                {carouselSlides.map((slide, index) => (
                  <button
                    key={slide.id}
                    type="button"
                    className={`dot ${currentSlide === index ? 'active' : ''}`}
                    onClick={() => setCurrentSlide(index)}
                    aria-label={`Go to slide ${index + 1}`}
                  />
                ))}
              </div>
            </div>
          </section>

          <main id="main-content" className="main-body">
            <section className="container cards-section">
              <div className="action-cards-grid">
                <div className="action-card">
                  <div className="card-header">
                    <span className="card-icon">🛣️</span>
                    <h3>
                      REPORT POTHOLE
                      <br />
                      GRIEVANCE
                    </h3>
                  </div>
                  <ul className="issue-list">
                    <li>Road Potholes</li>
                    <li>Surface Cave-ins</li>
                    <li>Waterlogged Pits</li>
                    <li>Damaged Asphalt</li>
                  </ul>
                  <button
                    type="button"
                    className="btn-card-navy"
                    onClick={() =>
                      navigateTo(
                        isDeptUser || isAdminUser ? 'dashboard' : 'lodge'
                      )
                    }
                  >
                    {isDeptUser
                      ? 'MANAGE QUEUE'
                      : isAdminUser
                      ? 'SUPERVISE QUEUE'
                      : 'FILE NOW'}
                  </button>
                </div>

                <div className="action-card">
                  <div className="card-header">
                    <span className="card-icon">🔎</span>
                    <h3>
                      TRACK YOUR
                      <br />
                      GRIEVANCE
                    </h3>
                  </div>
                  <form
                    className="card-track-form"
                    onSubmit={(e) => handleTrackSubmit(e, cardTrackId)}
                  >
                    <input
                      type="text"
                      placeholder="Track Grievance ID..."
                      value={cardTrackId}
                      onChange={(e) => setCardTrackId(e.target.value)}
                    />
                    <button type="submit" className="btn-card-gold">
                      TRACK STATUS
                    </button>
                  </form>
                </div>

                <div className="action-card">
                  <div className="card-header">
                    <span className="card-icon">🛡️</span>
                    <h3>
                      ESCALATION
                      <br />
                      &amp; CONTACTS
                    </h3>
                  </div>
                  <p className="card-description">
                    View Road Maintenance Nodal Officers and Escalation
                    contacts.
                  </p>
                  <button
                    type="button"
                    className="btn-card-navy"
                    onClick={() => navigateTo('officers')}
                  >
                    CONTACTS
                  </button>
                </div>
              </div>
            </section>

            <section className="container notice-section">
              <div className="notice-banner">
                <strong>IMPORTANT NOTICE:</strong> UrbanSync provides automated
                AI pothole detection for the Roads &amp; Pothole Maintenance
                Division. Any grievance sent by email will not be entertained.
              </div>
            </section>

            <section className="container info-grid-section">
              <div className="info-column">
                <h2>ABOUT URBANSYNC</h2>
                <p className="placeholder-text">
                  UrbanSync connects citizens, municipal engineering divisions,
                  and empaneled road contractors with real-time 4-phase tracking
                  and AI-assisted pothole severity assessment.
                </p>
              </div>

              <div className="info-column">
                <div className="feed-header-row">
                  <h2>LIVE CIVIC ACTIVITY FEED</h2>
                  <button
                    type="button"
                    className="btn-nav-back"
                    onClick={refreshAllFresh}
                    disabled={syncingData}
                  >
                    {syncingData ? 'Refreshing...' : '↻ Refresh'}
                  </button>
                </div>
                {feedGrievances.length === 0 ? (
                  <p className="placeholder-text">
                    No civic complaints registered yet.
                  </p>
                ) : (
                  <ul className="live-feed-list">
                    {feedGrievances.map((item) => {
                      const isResolved = item.status === 'Resolved';
                      return (
                        <li
                          key={item.id}
                          className={`live-feed-item ${
                            isResolved ? 'resolved' : 'ongoing'
                          }`}
                          onClick={() => {
                            if (!isDeptUser && !isAdminUser) {
                              navigateTo('status', { trackId: item.id });
                            }
                          }}
                        >
                          <span className="feed-dot">
                            {isResolved ? '✓' : '•'}
                          </span>
                          <span className="feed-text">
                            {isResolved
                              ? `The grievance (${item.category}) at ${item.location} has been resolved.`
                              : `A ${item.category} complaint at ${item.location} has been registered.`}
                          </span>
                          <span
                            className={`feed-tag ${
                              isResolved ? 'resolved' : 'ongoing'
                            }`}
                          >
                            {isResolved ? 'Resolved' : 'Registered'}
                          </span>
                        </li>
                      );
                    })}
                  </ul>
                )}
              </div>
            </section>
          </main>
        </>
      )}

      {/* VIEW: LOGIN & CITIZEN REGISTRATION */}
      {activeTab === 'auth' && <AuthPage onLoginSuccess={handleLoginSuccess} />}

      {/* VIEW: LODGE GRIEVANCE */}
      {activeTab === 'lodge' && (
        <LodgeGrievance
          currentUser={currentUser}
          departments={departments}
          onAddGrievance={handleAddGrievance}
          onNavigateToAuth={() => navigateTo('auth')}
          onTrackNewGrievance={(id) => navigateTo('status', { trackId: id })}
        />
      )}

      {/* VIEW: VIEW STATUS (4-PHASE TRACKING) */}
      {activeTab === 'status' && (
        <ViewStatus initialTrackId={selectedTrackId} trackNonce={trackNonce} />
      )}

      {/* VIEW: LOADING PROTECTED SESSION */}
      {authChecking &&
        (activeTab === 'dashboard' ||
          activeTab === 'contractors' ||
          (activeTab === 'departments' && getToken())) && (
          <main className="main-body">
            <div className="container" style={{ padding: '40px 16px' }}>
              <p>Loading your session...</p>
            </div>
          </main>
        )}

      {/* VIEW: PROTECTED ROUTE SIGN-IN PROMPT */}
      {!authChecking &&
        !currentUser &&
        (activeTab === 'dashboard' || activeTab === 'contractors') && (
          <main className="main-body">
            <div className="container" style={{ padding: '40px 16px' }}>
              <div className="login-required-box">
                <h3>Sign In Required</h3>
                <p>Please sign in to access your dashboard.</p>
                <button
                  type="button"
                  className="btn-login"
                  onClick={() => navigateTo('auth')}
                >
                  GO TO LOGIN / REGISTER
                </button>
              </div>
            </div>
          </main>
        )}

      {/* VIEW: CITIZEN DASHBOARD */}
      {!authChecking &&
        currentUser &&
        currentUser.role === 'user' &&
        activeTab === 'dashboard' && (
          <UserDashboard
            currentUser={currentUser}
            grievances={roleGrievances}
            onUpdateProfile={handleUpdateProfile}
            onNavigateToLodge={() => navigateTo('lodge')}
            onTrackGrievance={(id) => navigateTo('status', { trackId: id })}
          />
        )}

      {/* VIEW: DEPARTMENT WORKBENCH & CONTRACTORS */}
      {!authChecking &&
        isDeptUser &&
        (activeTab === 'dashboard' || activeTab === 'contractors') && (
          <DeptDashboard
            activeSubView={
              activeTab === 'contractors' ? 'contractors' : 'workbench'
            }
            currentUser={currentUser}
            grievances={roleGrievances}
            contractors={contractors}
            onGrievanceMutated={handleGrievanceMutated}
            onAddContractor={handleAddContractor}
          />
        )}

      {/* VIEW: ADMIN SUPERVISION & DEPARTMENTS MANAGEMENT */}
      {!authChecking &&
        isAdminUser &&
        (activeTab === 'dashboard' || activeTab === 'departments') && (
          <AdminDashboard
            activeSubView={
              activeTab === 'departments' ? 'departments' : 'overview'
            }
            grievances={roleGrievances}
            departments={departments}
            onAddDepartment={handleAddDepartment}
            onDeleteDepartment={handleDeleteDepartment}
          />
        )}

      {/* VIEW: NODAL OFFICER, DEPARTMENTS & FAQS */}
      {(activeTab === 'officers' ||
        (activeTab === 'departments' && !isAdminUser && !authChecking) ||
        activeTab === 'faqs') && <PublicInfoPages activeTab={activeTab} />}

      {/* 8. Clean Footer */}
      <footer className="site-footer">
        <div className="footer-bottom">
          <div className="container">
            <p>Copyright &copy; 2026 UrbanSync. All rights reserved.</p>
          </div>
        </div>
      </footer>
    </div>
  );
}

export default App;
