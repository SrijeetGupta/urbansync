import React, { useState } from 'react';
import './AdminDashboard.css';
import { resolveImageUrl } from '../../api/client';

function AdminDashboard({
  activeSubView, // 'overview' or 'departments'
  grievances,
  departments,
  onAddDepartment,
  onDeleteDepartment,
}) {
  const [statusFilter, setStatusFilter] = useState('All');

  // Add Department form state
  const [deptName, setDeptName] = useState('');
  const [headName, setHeadName] = useState('');
  const [deptEmail, setDeptEmail] = useState('');
  const [deptPassword, setDeptPassword] = useState('');
  const [deptCategory, setDeptCategory] = useState('');
  const [deptErr, setDeptErr] = useState('');
  const [deptMsg, setDeptMsg] = useState('');
  const [submittingDept, setSubmittingDept] = useState(false);

  const totalCount = grievances.length;
  const pendingCount = grievances.filter((g) => g.status === 'Submitted').length;
  const activeCount = grievances.filter(
    (g) => g.status === 'Accepted' || g.status === 'In Progress'
  ).length;
  const resolvedCount = grievances.filter((g) => g.status === 'Resolved').length;
  const rejectedCount = grievances.filter((g) => g.status === 'Declined').length;

  const filteredGrievances =
    statusFilter === 'All'
      ? grievances
      : grievances.filter((g) => g.status === statusFilter);

  const getActiveWorkloadCount = (dept) => {
    if (typeof dept.activeComplaints === 'number') {
      return dept.activeComplaints;
    }
    return grievances.filter((g) => {
      const isUnfinished =
        g.status === 'Submitted' ||
        g.status === 'Accepted' ||
        g.status === 'In Progress';
      if (!isUnfinished) return false;
      return g.departmentId === dept.id;
    }).length;
  };

  const handleAddDepartmentSubmit = async (e) => {
    e.preventDefault();
    setDeptErr('');
    setDeptMsg('');

    const cleanDept = deptName.trim();
    const cleanHead = headName.trim();
    const cleanEmail = deptEmail.trim().toLowerCase();
    const cleanCategory = deptCategory.trim() || cleanDept;
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!cleanDept || !cleanHead) {
      setDeptErr('Please enter both Department Name and Nodal Official Name.');
      return;
    }
    if (!emailRegex.test(cleanEmail)) {
      setDeptErr('Please enter a valid official email address.');
      return;
    }
    if (!deptPassword || deptPassword.length < 8) {
      setDeptErr('Department login password must be at least 8 characters long.');
      return;
    }

    setSubmittingDept(true);
    try {
      await onAddDepartment({
        name: cleanDept,
        category: cleanCategory,
        head: cleanHead,
        email: cleanEmail,
        password: deptPassword,
      });
      setDeptName('');
      setHeadName('');
      setDeptEmail('');
      setDeptPassword('');
      setDeptCategory('');
      setDeptMsg(
        `Department "${cleanDept}" added. Department head can now sign in with Email: ${cleanEmail} and the password you set.`
      );
    } catch (err) {
      setDeptErr(err.message || 'Failed to add department.');
    } finally {
      setSubmittingDept(false);
    }
  };

  const handleDeleteClick = async (dept) => {
    setDeptErr('');
    setDeptMsg('');

    try {
      await onDeleteDepartment(dept.id);
      setDeptMsg(`Department "${dept.name}" has been removed.`);
    } catch (err) {
      setDeptErr(err.message || `Cannot delete "${dept.name}".`);
    }
  };

  return (
    <main id="main-content" className="admin-page-wrapper">
      <div className="container admin-container">
        {activeSubView === 'departments' ? (
          <div className="admin-dept-grid">
            <div className="admin-dept-box">
              <h3>Add Municipal Department</h3>
              <p className="admin-dept-sub">
                Register new civic departments (such as Street Lighting or
                Sanitation &amp; Garbage). AI pothole detection remains scoped
                exclusively to the Pothole department.
              </p>

              <form
                onSubmit={handleAddDepartmentSubmit}
                style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}
              >
                <div className="admin-field">
                  <label>Department Name *</label>
                  <input
                    type="text"
                    placeholder="e.g., Street Lighting & Electrical Division"
                    value={deptName}
                    onChange={(e) => setDeptName(e.target.value)}
                    required
                  />
                </div>

                <div className="admin-field">
                  <label>Civic Issue Scope</label>
                  <input
                    type="text"
                    placeholder="e.g., Broken Streetlights & Dark Zones"
                    value={deptCategory}
                    onChange={(e) => setDeptCategory(e.target.value)}
                  />
                </div>

                <div className="admin-field">
                  <label>Department Head / Official Name *</label>
                  <input
                    type="text"
                    placeholder="e.g., Amit Verma"
                    value={headName}
                    onChange={(e) => setHeadName(e.target.value)}
                    required
                  />
                </div>

                <div className="admin-field">
                  <label>Official Department Email (Login ID) *</label>
                  <input
                    type="email"
                    placeholder="e.g., lighting.dept@urbansync.com"
                    value={deptEmail}
                    onChange={(e) => setDeptEmail(e.target.value)}
                    required
                  />
                </div>

                <div className="admin-field">
                  <label>Department Head Login Password (Min 8 chars) *</label>
                  <input
                    type="password"
                    minLength={8}
                    placeholder="Set login password for department head"
                    value={deptPassword}
                    onChange={(e) => setDeptPassword(e.target.value)}
                    required
                  />
                </div>

                {deptErr && (
                  <p
                    style={{
                      color: '#991b1b',
                      fontSize: '0.84rem',
                      fontWeight: 600,
                    }}
                  >
                    {deptErr}
                  </p>
                )}
                {deptMsg && (
                  <p
                    style={{
                      color: '#166534',
                      fontSize: '0.86rem',
                      fontWeight: 700,
                    }}
                  >
                    ✓ {deptMsg}
                  </p>
                )}

                <div>
                  <button
                    type="submit"
                    className="btn-admin-primary"
                    disabled={submittingDept}
                  >
                    {submittingDept ? 'ADDING...' : '+ ADD DEPARTMENT'}
                  </button>
                </div>
              </form>
            </div>

            <div className="admin-dept-box">
              <h3>Manage Departments ({departments.length})</h3>
              <p className="admin-dept-sub">
                A department can only be deleted when it has zero active or
                uncompleted grievances assigned to it.
              </p>

              <ul className="admin-dept-list">
                {departments.map((dept) => {
                  const activeTasks = getActiveWorkloadCount(dept);
                  const isLocked = activeTasks > 0 || dept.isPrimaryRoads;
                  return (
                    <li key={dept.id} className="admin-dept-item">
                      <div>
                        <div className="d-name">{dept.name}</div>
                        <div className="d-meta">
                          <b>Scope:</b> {dept.category || 'Civic Maintenance'}
                        </div>
                        <div className="d-meta">
                          <b>Department Head:</b> {dept.head}
                        </div>
                        <div className="d-meta">
                          <b>Official Email:</b> {dept.email}
                        </div>
                        <div className="d-meta">
                          <b>Pothole AI:</b>{' '}
                          {dept.aiEnabled ? 'Enabled' : 'Not Applicable'}
                        </div>
                        <span
                          className={`dept-work-tag ${
                            isLocked ? 'busy' : 'idle'
                          }`}
                        >
                          {dept.isPrimaryRoads
                            ? `Primary Division (${activeTasks} Active)`
                            : activeTasks > 0
                            ? `${activeTasks} Active Complaint(s) — Locked`
                            : '0 Active Complaints — Ready to Remove'}
                        </span>
                      </div>

                      <button
                        type="button"
                        className="btn-delete-dept"
                        disabled={isLocked}
                        title={
                          dept.isPrimaryRoads
                            ? 'Primary Roads & Pothole Maintenance Division cannot be deleted'
                            : activeTasks > 0
                            ? 'Cannot delete while complaints are still pending or in progress'
                            : 'Delete this department'
                        }
                        onClick={() => handleDeleteClick(dept)}
                      >
                        DELETE
                      </button>
                    </li>
                  );
                })}
              </ul>
            </div>
          </div>
        ) : (
          <>
            <div className="admin-header-card">
              <h2>Admin Supervision — Portal Grievance Overview</h2>
              <p>
                Supervise all filed complaints, monitor AI assessments and
                restoration stages, inspect contractor assignments, and verify
                completion proof.
              </p>

              <div className="admin-stats-grid">
                <div className="admin-stat-tile">
                  <div className="count">{totalCount}</div>
                  <div className="label">Total Filed</div>
                </div>
                <div className="admin-stat-tile">
                  <div className="count">{pendingCount}</div>
                  <div className="label">Pending Review</div>
                </div>
                <div className="admin-stat-tile">
                  <div className="count">{activeCount}</div>
                  <div className="label">Active Repairs</div>
                </div>
                <div className="admin-stat-tile">
                  <div className="count">{resolvedCount}</div>
                  <div className="label">Resolved</div>
                </div>
                <div className="admin-stat-tile">
                  <div className="count">{rejectedCount}</div>
                  <div className="label">Rejected</div>
                </div>
              </div>
            </div>

            <div className="admin-filter-bar">
              {[
                { key: 'All', label: `All (${totalCount})` },
                { key: 'Submitted', label: `Pending Review (${pendingCount})` },
                { key: 'Accepted', label: 'Contractor Mobilized' },
                { key: 'In Progress', label: 'Restoration Underway' },
                { key: 'Resolved', label: `Resolved (${resolvedCount})` },
                { key: 'Declined', label: `Rejected (${rejectedCount})` },
              ].map((tab) => (
                <button
                  key={tab.key}
                  type="button"
                  className={`admin-filter-btn ${
                    statusFilter === tab.key ? 'active' : ''
                  }`}
                  onClick={() => setStatusFilter(tab.key)}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            <div className="admin-grievance-list">
              {filteredGrievances.length === 0 ? (
                <div className="admin-grievance-card">
                  <p style={{ color: '#64748b' }}>
                    No grievances found in this status filter.
                  </p>
                </div>
              ) : (
                filteredGrievances.map((item) => {
                  const displayPhoto =
                    item.status === 'Resolved' && item.resolutionPhoto
                      ? resolveImageUrl(item.resolutionPhoto)
                      : resolveImageUrl(item.beforePhoto);

                  return (
                    <div key={item.id} className="admin-grievance-card">
                      <div className="admin-card-top">
                        <div>
                          <div className="admin-card-id">
                            {item.id} &bull; {item.category || 'Road Pothole'}
                          </div>
                          <div className="admin-card-meta">
                            {item.departmentName} &bull; Lodged:{' '}
                            {item.submittedDate} &bull; Last Updated:{' '}
                            {item.updatedDate}
                          </div>
                        </div>
                        <span
                          className={`admin-status-badge ${item.status
                            .toLowerCase()
                            .replace(/\s+/g, '-')}`}
                        >
                          {item.status}
                        </span>
                      </div>

                      <div className="admin-card-body">
                        <div className="admin-info-col">
                          <p>
                            <b>Citizen:</b> {item.citizenName}
                          </p>
                          <p>
                            <b>Location:</b> {item.location}
                          </p>
                          {item.coordinates && (
                            <p>
                              <b>Coordinates:</b> {item.coordinates}
                            </p>
                          )}
                          <p>
                            <b>Description:</b> {item.description}
                          </p>
                          {item.aiEvaluated ? (
                            <p>
                              <b>AI Pothole Assessment:</b> Severity{' '}
                              {item.aiSeverityLevel} (Score: {item.aiScore}/100,
                              Potholes: {item.aiPotholeCount})
                            </p>
                          ) : (
                            item.aiMessage && (
                              <p>
                                <b>AI Status:</b> {item.aiMessage}
                              </p>
                            )
                          )}
                          <p>
                            <b>Assigned Contractor:</b>{' '}
                            {item.contractorName || 'Not yet assigned'}
                            {item.contractorEmail
                              ? ` (${item.contractorEmail})`
                              : ''}
                          </p>
                          <p>
                            <b>Department Remarks:</b>{' '}
                            {item.deptRemarks || 'Awaiting review'}
                          </p>
                        </div>

                        <div className="admin-photo-box">
                          <span>
                            {item.status === 'Resolved' && item.resolutionPhoto
                              ? 'Verified Resolution Photo'
                              : 'Reported Site Photo'}
                          </span>
                          {displayPhoto ? (
                            <img src={displayPhoto} alt="Grievance site" />
                          ) : (
                            <p style={{ color: '#64748b', fontSize: '0.84rem' }}>
                              No photo attached
                            </p>
                          )}
                        </div>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </>
        )}
      </div>
    </main>
  );
}

export default AdminDashboard;
