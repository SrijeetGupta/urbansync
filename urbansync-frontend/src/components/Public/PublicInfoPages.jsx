import React, { useState, useEffect } from 'react';
import './PublicInfoPages.css';
import { publicApi } from '../../api/client';

const FALLBACK_NODAL_OFFICER = {
  initials: 'AK',
  name: 'Aman Kumar',
  designation: 'Chief Nodal Officer & Central Portal Administrator',
  division: 'Central, North, South, East & West Zones (All Zones)',
  email: 'aman.kumar@urbansync.com',
  officeHours: 'Mon – Sat, 10:00 AM – 6:00 PM',
};

const FALLBACK_DEPARTMENT_OFFICIALS = [
  {
    initials: 'RK',
    name: 'Ravi Kumar',
    designation: 'Executive Engineer — Roads & Pothole Maintenance',
    division: 'Central & North Zone',
    email: 'ravi.kumar@urbansync.com',
    officeHours: 'Mon – Sat, 10:00 AM – 5:30 PM',
  },
  {
    initials: 'KS',
    name: 'Kiran Sharma',
    designation: 'Assistant Executive Engineer — Asphalt & Surface Works',
    division: 'South & East Zone',
    email: 'kiran.sharma@urbansync.com',
    officeHours: 'Mon – Sat, 10:00 AM – 5:30 PM',
  },
  {
    initials: 'PV',
    name: 'Pooja Verma',
    designation: 'Assistant Engineer — Field Inspection & Restoration',
    division: 'West Zone & Arterial Roads',
    email: 'pooja.verma@urbansync.com',
    officeHours: 'Mon – Sat, 10:00 AM – 5:00 PM',
  },
];

const FALLBACK_FAQS = [
  {
    q: 'What types of civic issues can be reported on UrbanSync?',
    a: 'Currently UrbanSync handles road pothole detection and surface damage grievances—including road potholes, surface cave-ins, waterlogged pits, and damaged asphalt—as well as other registered municipal departments.',
  },
  {
    q: 'Do I need to register before lodging a complaint?',
    a: 'Yes. Citizens must register with their name, mobile number, address, and a valid email address before submitting a grievance.',
  },
  {
    q: 'Which image file formats are allowed for photographs?',
    a: 'Only JPG, JPEG, PNG, and GIF image files are allowed for site photos, and JPG/JPEG/PNG for completion proof uploads.',
  },
  {
    q: 'How are complaints tracked and marked resolved?',
    a: 'Accepted complaints move through 4 phases with timestamps and department feedback—(1) Complaint Lodged, (2) Contractor Mobilized, (3) Restoration Underway, and (4) Surface Restored.',
  },
];

function PublicInfoPages({ activeTab }) {
  const [openFaqIndex, setOpenFaqIndex] = useState(0);
  const [nodalOfficer, setNodalOfficer] = useState(FALLBACK_NODAL_OFFICER);
  const [departmentOfficials, setDepartmentOfficials] = useState(
    FALLBACK_DEPARTMENT_OFFICIALS
  );
  const [faqItems, setFaqItems] = useState(FALLBACK_FAQS);

  useEffect(() => {
    publicApi
      .getOfficers()
      .then((data) => {
        if (data?.centralNodalOfficer) {
          setNodalOfficer(data.centralNodalOfficer);
        }
        if (Array.isArray(data?.departmentOfficials)) {
          setDepartmentOfficials(data.departmentOfficials);
        }
      })
      .catch(() => {});

    publicApi
      .getFaqs()
      .then((data) => {
        if (Array.isArray(data) && data.length > 0) {
          setFaqItems(data);
        }
      })
      .catch(() => {});
  }, []);

  if (activeTab === 'officers') {
    return (
      <main id="main-content" className="public-page-wrapper">
        <div className="container public-container">
          <div className="public-header-card">
            <h2>Nodal Officer</h2>
            <p>
              Central governing authority overseeing all zones across UrbanSync.
            </p>
          </div>

          <div className="nodal-profile-card">
            <div
              className="profile-badge-circle"
              aria-label={nodalOfficer.name}
            >
              {nodalOfficer.initials}
            </div>
            <div className="profile-card-body">
              <h3>{nodalOfficer.name}</h3>
              <div className="profile-designation">
                {nodalOfficer.designation}
              </div>
              <div className="profile-fields">
                <div>
                  <b>Division:</b> {nodalOfficer.division}
                </div>
                <div>
                  <b>Email:</b> {nodalOfficer.email}
                </div>
                <div>
                  <b>Office Hours:</b> {nodalOfficer.officeHours}
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>
    );
  }

  if (activeTab === 'departments') {
    return (
      <main id="main-content" className="public-page-wrapper">
        <div className="container public-container">
          <div className="public-header-card">
            <h2>Department Officials</h2>
            <p>
              Roads &amp; Pothole Maintenance officials handling complaint
              review and road restoration.
            </p>
          </div>

          <div className="officials-three-grid">
            {departmentOfficials.map((official, idx) => (
              <div key={idx} className="official-profile-card">
                <div
                  className="profile-badge-circle small"
                  aria-label={official.name}
                >
                  {official.initials}
                </div>
                <h3>{official.name}</h3>
                <div className="profile-designation">
                  {official.designation}
                </div>
                <div className="profile-fields">
                  <div>
                    <b>Division:</b> {official.division}
                  </div>
                  <div>
                    <b>Email:</b> {official.email}
                  </div>
                  <div>
                    <b>Office Hours:</b> {official.officeHours}
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </main>
    );
  }

  return (
    <main id="main-content" className="public-page-wrapper">
      <div className="container public-container">
        <div className="public-header-card">
          <h2>Frequently Asked Questions (FAQs)</h2>
          <p>Common questions about reporting potholes and tracking status.</p>
        </div>

        <div className="faq-list">
          {faqItems.map((item, idx) => {
            const isOpen = openFaqIndex === idx;
            return (
              <div key={idx} className="faq-item">
                <button
                  type="button"
                  className="faq-question-btn"
                  onClick={() => setOpenFaqIndex(isOpen ? -1 : idx)}
                >
                  <span>{item.q}</span>
                  <span className="faq-toggle-icon">{isOpen ? '−' : '+'}</span>
                </button>
                {isOpen && <div className="faq-answer">{item.a}</div>}
              </div>
            );
          })}
        </div>
      </div>
    </main>
  );
}

export default PublicInfoPages;
