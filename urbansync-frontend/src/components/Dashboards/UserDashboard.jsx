import React, { useState } from 'react';
import './UserDashboard.css';

function getInitials(name = '') {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'U';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function extractTenDigits(contact = '') {
  const digits = contact.replace(/\D/g, '');
  if (digits.length > 10 && digits.startsWith('91')) {
    return digits.slice(2, 12);
  }
  return digits.slice(-10);
}

function getStatusBadgeClass(status = '') {
  return status.toLowerCase().replace(/\s+/g, '-');
}

function UserDashboard({
  currentUser,
  grievances,
  onUpdateProfile,
  onNavigateToLodge,
  onTrackGrievance,
}) {
  const [isEditing, setIsEditing] = useState(false);
  const [formData, setFormData] = useState({
    name: currentUser.name || '',
    email: currentUser.email || '',
    contact: extractTenDigits(currentUser.contact || ''),
    address: currentUser.address || '',
  });
  const [formError, setFormError] = useState('');
  const [saveMessage, setSaveMessage] = useState('');
  const [saving, setSaving] = useState(false);

  const myGrievances = grievances.filter(
    (g) => g.citizenId === currentUser.id
  );
  const totalCount = myGrievances.length;
  const pendingCount = myGrievances.filter(
    (g) => g.status === 'Submitted'
  ).length;
  const activeCount = myGrievances.filter(
    (g) => g.status === 'Accepted' || g.status === 'In Progress'
  ).length;
  const resolvedCount = myGrievances.filter(
    (g) => g.status === 'Resolved'
  ).length;

  const initials = getInitials(currentUser.name);

  const handleStartEdit = () => {
    setFormData({
      name: currentUser.name || '',
      email: currentUser.email || '',
      contact: extractTenDigits(currentUser.contact || ''),
      address: currentUser.address || '',
    });
    setFormError('');
    setSaveMessage('');
    setIsEditing(true);
  };

  const handleCancelEdit = () => {
    setFormError('');
    setIsEditing(false);
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setFormError('');
    setSaveMessage('');

    const cleanName = formData.name.trim();
    const cleanEmail = formData.email.trim();
    const cleanDigits = formData.contact.replace(/\D/g, '');
    const cleanAddress = formData.address.trim();

    if (!cleanName || !cleanEmail || !cleanDigits || !cleanAddress) {
      setFormError('All profile fields are required.');
      return;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(cleanEmail)) {
      setFormError('Please enter a valid Email ID.');
      return;
    }

    if (cleanDigits.length !== 10) {
      setFormError('Please enter a valid 10-digit mobile number after +91.');
      return;
    }

    setSaving(true);
    try {
      await onUpdateProfile({
        name: cleanName,
        email: cleanEmail,
        contact: `+91${cleanDigits}`,
        address: cleanAddress,
      });
      setIsEditing(false);
      setSaveMessage('Your profile details have been updated.');
    } catch (err) {
      setFormError(err.message || 'Failed to update profile.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <main id="main-content" className="user-dashboard-wrapper">
      <div className="container user-dashboard-container">
        <section className="user-profile-card" aria-labelledby="profile-heading">
          <div className="user-profile-top">
            <div className="user-profile-identity">
              <div className="user-avatar-circle" aria-hidden="true">
                {initials}
              </div>
              <div>
                <div className="user-title-row">
                  <h2 id="profile-heading">{currentUser.name}</h2>
                  <span className="user-role-chip">Registered Citizen</span>
                </div>
                <p className="user-id-meta">Citizen ID: {currentUser.id}</p>
              </div>
            </div>

            <div className="user-profile-header-actions">
              {!isEditing && (
                <button
                  type="button"
                  className="btn-profile-edit"
                  onClick={handleStartEdit}
                >
                  Edit Profile
                </button>
              )}
              <button
                type="button"
                className="btn-profile-lodge"
                onClick={onNavigateToLodge}
              >
                + Lodge Grievance
              </button>
            </div>
          </div>

          {formError && (
            <div className="profile-alert error" role="alert">
              {formError}
            </div>
          )}
          {saveMessage && (
            <div className="profile-alert success" role="status">
              {saveMessage}
            </div>
          )}

          {isEditing ? (
            <form className="profile-edit-form" onSubmit={handleSaveProfile}>
              <div className="profile-edit-grid">
                <div className="profile-form-group">
                  <label htmlFor="profile-name">Full Name</label>
                  <input
                    id="profile-name"
                    type="text"
                    value={formData.name}
                    onChange={(e) =>
                      setFormData((prev) => ({ ...prev, name: e.target.value }))
                    }
                    required
                  />
                </div>

                <div className="profile-form-group">
                  <label htmlFor="profile-email">Email ID</label>
                  <input
                    id="profile-email"
                    type="email"
                    value={formData.email}
                    onChange={(e) =>
                      setFormData((prev) => ({
                        ...prev,
                        email: e.target.value,
                      }))
                    }
                    required
                  />
                </div>

                <div className="profile-form-group">
                  <label htmlFor="profile-contact">Contact Number</label>
                  <div className="profile-phone-wrapper">
                    <span className="profile-phone-prefix">+91</span>
                    <input
                      id="profile-contact"
                      type="tel"
                      maxLength={10}
                      value={formData.contact}
                      onChange={(e) =>
                        setFormData((prev) => ({
                          ...prev,
                          contact: e.target.value.replace(/\D/g, '').slice(0, 10),
                        }))
                      }
                      required
                    />
                  </div>
                </div>

                <div className="profile-form-group">
                  <label htmlFor="profile-address">Address</label>
                  <input
                    id="profile-address"
                    type="text"
                    value={formData.address}
                    onChange={(e) =>
                      setFormData((prev) => ({
                        ...prev,
                        address: e.target.value,
                      }))
                    }
                    required
                  />
                </div>
              </div>

              <div className="profile-edit-actions">
                <button
                  type="button"
                  className="btn-profile-cancel"
                  onClick={handleCancelEdit}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="btn-profile-save"
                  disabled={saving}
                >
                  {saving ? 'Saving...' : 'Save Changes'}
                </button>
              </div>
            </form>
          ) : (
            <dl className="user-profile-details-grid">
              <div className="profile-detail-box">
                <dt>Full Name</dt>
                <dd>{currentUser.name}</dd>
              </div>
              <div className="profile-detail-box">
                <dt>Email ID</dt>
                <dd>{currentUser.email}</dd>
              </div>
              <div className="profile-detail-box">
                <dt>Contact Number</dt>
                <dd>{currentUser.contact}</dd>
              </div>
              <div className="profile-detail-box">
                <dt>Registered Address</dt>
                <dd>{currentUser.address || 'Not provided'}</dd>
              </div>
            </dl>
          )}
        </section>

        <section className="user-stats-card" aria-label="Grievance summary">
          <div className="user-section-header">
            <div>
              <h3>My Grievance Overview</h3>
              <p>Track all civic complaints submitted from your account.</p>
            </div>
          </div>

          <div className="user-stats-grid">
            <div className="user-stat-tile">
              <div className="user-stat-count">{totalCount}</div>
              <div className="user-stat-label">Total Submitted</div>
            </div>
            <div className="user-stat-tile">
              <div className="user-stat-count">{pendingCount}</div>
              <div className="user-stat-label">Pending Review</div>
            </div>
            <div className="user-stat-tile">
              <div className="user-stat-count">{activeCount}</div>
              <div className="user-stat-label">In Progress</div>
            </div>
            <div className="user-stat-tile">
              <div className="user-stat-count">{resolvedCount}</div>
              <div className="user-stat-label">Resolved</div>
            </div>
          </div>
        </section>

        <section className="user-grievances-card" aria-label="My grievances">
          <div className="user-section-header">
            <div>
              <h3>My Registered Grievances</h3>
              <p>
                Click &ldquo;Track Status&rdquo; on any grievance to view its
                4-phase repair timeline and AI assessment.
              </p>
            </div>
          </div>

          {myGrievances.length === 0 ? (
            <div className="user-empty-grievances">
              <p>You have not lodged any grievances yet.</p>
              <button
                type="button"
                className="btn-profile-lodge"
                onClick={onNavigateToLodge}
              >
                Lodge Your First Grievance
              </button>
            </div>
          ) : (
            <div className="user-grievance-list">
              {myGrievances.map((item) => (
                <article key={item.id} className="user-grievance-item">
                  <div className="user-grievance-main">
                    <div className="user-grievance-top-row">
                      <strong className="user-grievance-id">{item.id}</strong>
                      <span
                        className={`user-status-badge ${getStatusBadgeClass(
                          item.status
                        )}`}
                      >
                        {item.status}
                      </span>
                    </div>
                    <p className="user-grievance-location">
                      <strong>{item.category}</strong> &mdash; {item.location}
                    </p>
                    <p className="user-grievance-desc">{item.description}</p>
                    {item.aiEvaluated && (
                      <p className="user-grievance-date">
                        AI Severity: <b>{item.aiSeverityLevel}</b> (Score:{' '}
                        {item.aiScore}/100, Potholes: {item.aiPotholeCount})
                      </p>
                    )}
                    <p className="user-grievance-date">
                      Submitted: {item.submittedDate} &bull; Last Updated:{' '}
                      {item.updatedDate}
                    </p>
                  </div>

                  <div className="user-grievance-action">
                    <button
                      type="button"
                      className="btn-track-item"
                      onClick={() => onTrackGrievance(item.id)}
                    >
                      Track Status
                    </button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      </div>
    </main>
  );
}

export default UserDashboard;
