import React, { useState, useEffect } from 'react';
import './LodgeGrievance.css';

// Default map center: Bhubaneswar, Odisha
const DEFAULT_COORDS = { lat: 20.2961, lng: 85.8245 };

const ALLOWED_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/gif'];
const ALLOWED_IMAGE_EXTENSIONS = ['.jpg', '.jpeg', '.png', '.gif'];

const POTHOLE_CATEGORIES = [
  'Road Pothole',
  'Surface Cave-in',
  'Waterlogged Pit',
  'Damaged Asphalt',
];

function LodgeGrievance({
  currentUser,
  departments = [],
  onAddGrievance,
  onNavigateToAuth,
  onTrackNewGrievance,
}) {
  const [selectedDeptId, setSelectedDeptId] = useState('');
  const [issueType, setIssueType] = useState('Road Pothole');
  const [description, setDescription] = useState('');
  const [location, setLocation] = useState('');
  const [coords, setCoords] = useState(DEFAULT_COORDS);
  const [pinPosition, setPinPosition] = useState({ x: 50, y: 50 });
  const [zoomScale, setZoomScale] = useState(1);
  const [locatingGps, setLocatingGps] = useState(false);

  const [selectedFile, setSelectedFile] = useState(null);
  const [photoPreview, setPhotoPreview] = useState('');
  const [photoError, setPhotoError] = useState('');
  const [submitError, setSubmitError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submittedReceipt, setSubmittedReceipt] = useState(null);

  useEffect(() => {
    if (departments.length > 0 && !selectedDeptId) {
      const primary = departments.find((d) => d.isPrimaryRoads) || departments[0];
      setSelectedDeptId(primary.id);
      if (!primary.isPrimaryRoads && primary.category) {
        setIssueType(primary.category);
      }
    }
  }, [departments, selectedDeptId]);

  useEffect(() => {
    return () => {
      if (photoPreview && photoPreview.startsWith('blob:')) {
        URL.revokeObjectURL(photoPreview);
      }
    };
  }, [photoPreview]);

  const selectedDept =
    departments.find((d) => d.id === selectedDeptId) || null;
  const isPotholeDept = selectedDept ? Boolean(selectedDept.aiEnabled || selectedDept.isPrimaryRoads) : true;

  const handleDepartmentChange = (deptId) => {
    setSelectedDeptId(deptId);
    const dept = departments.find((d) => d.id === deptId);
    if (dept) {
      if (dept.isPrimaryRoads || dept.aiEnabled) {
        setIssueType('Road Pothole');
      } else {
        setIssueType(dept.category || dept.name);
      }
    }
  };

  const handleUseCurrentLocation = () => {
    if (!navigator.geolocation) {
      alert('Geolocation is not supported by your browser.');
      return;
    }

    setLocatingGps(true);
    navigator.geolocation.getCurrentPosition(
      (position) => {
        const lat = Number(position.coords.latitude.toFixed(5));
        const lng = Number(position.coords.longitude.toFixed(5));
        setCoords({ lat, lng });
        setPinPosition({ x: 50, y: 50 });
        if (!location.trim()) {
          setLocation(`Pinned GPS Location (${lat}, ${lng})`);
        }
        setLocatingGps(false);
      },
      () => {
        alert(
          'Unable to fetch device GPS location. You can click directly on the map to drop a pin or type the address.'
        );
        setLocatingGps(false);
      }
    );
  };

  const handleZoomIn = (e) => {
    e.stopPropagation();
    setZoomScale((prev) => Math.min(2.5, Number((prev * 1.35).toFixed(2))));
  };

  const handleZoomOut = (e) => {
    e.stopPropagation();
    setZoomScale((prev) => Math.max(0.4, Number((prev / 1.35).toFixed(2))));
  };

  const handleMapClick = (e) => {
    const rect = e.currentTarget.getBoundingClientRect();
    const clickX = e.clientX - rect.left;
    const clickY = e.clientY - rect.top;

    const pctX = Math.max(5, Math.min(95, (clickX / rect.width) * 100));
    const pctY = Math.max(10, Math.min(95, (clickY / rect.height) * 100));

    const baseLngSpan = 0.03 / zoomScale;
    const baseLatSpan = 0.02 / zoomScale;

    const deltaLng = ((pctX - 50) / 100) * baseLngSpan;
    const deltaLat = ((50 - pctY) / 100) * baseLatSpan;

    const newLat = Number((coords.lat + deltaLat).toFixed(5));
    const newLng = Number((coords.lng + deltaLng).toFixed(5));

    setPinPosition({ x: pctX, y: pctY });
    setCoords({ lat: newLat, lng: newLng });
    if (!location.trim() || location.startsWith('Pinned Location')) {
      setLocation(`Pinned Location (${newLat}, ${newLng})`);
    }
  };

  const handlePhotoChange = (e) => {
    const file = e.target.files && e.target.files[0];
    if (!file) {
      setSelectedFile(null);
      setPhotoPreview('');
      setPhotoError('');
      return;
    }

    const lowerName = file.name.toLowerCase();
    const hasValidExt = ALLOWED_IMAGE_EXTENSIONS.some((ext) =>
      lowerName.endsWith(ext)
    );
    const hasValidMime = ALLOWED_IMAGE_TYPES.includes(file.type.toLowerCase());

    if (!hasValidExt || !hasValidMime) {
      e.target.value = '';
      setSelectedFile(null);
      setPhotoPreview('');
      setPhotoError(
        'Only JPG, JPEG, PNG, and GIF image files are allowed.'
      );
      return;
    }

    setPhotoError('');
    setSelectedFile(file);
    setPhotoPreview(URL.createObjectURL(file));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitError('');

    if (photoError) {
      setSubmitError('Please upload a valid JPG, JPEG, PNG, or GIF image.');
      return;
    }

    if (!description.trim() || !location.trim()) {
      setSubmitError('Please enter the detailed description and road location.');
      return;
    }

    const formData = new FormData();
    if (selectedDeptId) {
      formData.append('departmentId', selectedDeptId);
    }
    formData.append('category', issueType.trim() || 'Road Pothole');
    formData.append('location', location.trim());
    formData.append('coordinates', `${coords.lat}, ${coords.lng}`);
    formData.append('description', description.trim());
    if (selectedFile) {
      formData.append('image', selectedFile);
    }

    setSubmitting(true);
    try {
      const createdGrievance = await onAddGrievance(formData);
      setSubmittedReceipt(createdGrievance);
      setDescription('');
      setLocation('');
      setSelectedFile(null);
      setPhotoPreview('');
      setPhotoError('');
    } catch (err) {
      setSubmitError(err.message || 'Failed to register grievance. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  const halfLng = 0.015 / zoomScale;
  const halfLat = 0.01 / zoomScale;
  const bbox = `${coords.lng - halfLng}%2C${coords.lat - halfLat}%2C${
    coords.lng + halfLng
  }%2C${coords.lat + halfLat}`;
  const mapUrl = `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik`;

  return (
    <main id="main-content" className="grievance-page-wrapper">
      <div className="container grievance-container">
        <div className="grievance-card">
          <div className="grievance-header">
            <h2>Register Civic Grievance</h2>
            <p>
              Select the department and issue type, describe the problem, pin or
              enter the location, and upload a site photograph.
            </p>
          </div>

          {!currentUser || currentUser.role !== 'user' ? (
            <div className="login-required-box">
              <h3>Citizen Sign-In Required</h3>
              <p>
                Please sign in with a registered Citizen account to register a
                grievance and receive an instant Registration ID.
              </p>
              <button
                type="button"
                className="btn-submit-grievance"
                onClick={onNavigateToAuth}
              >
                GO TO CITIZEN LOGIN / REGISTER
              </button>
            </div>
          ) : submittedReceipt ? (
            <div className="receipt-box">
              <h3>✓ Grievance Registered Successfully</h3>
              <p>Your instant Registration ID has been generated:</p>
              <div className="receipt-id-badge">{submittedReceipt.id}</div>

              <div className="receipt-details">
                <span>
                  <b>Citizen:</b> {submittedReceipt.citizenName} (
                  {submittedReceipt.citizenContact})
                </span>
                <span>
                  <b>Department:</b> {submittedReceipt.departmentName}
                </span>
                <span>
                  <b>Grievance Type:</b> {submittedReceipt.category}
                </span>
                <span>
                  <b>Location:</b> {submittedReceipt.location}
                </span>
                <span>
                  <b>Coordinates:</b> {submittedReceipt.coordinates}
                </span>
                <span>
                  <b>Status:</b> {submittedReceipt.status}
                </span>
                {submittedReceipt.beforeImageId && (
                  <span>
                    <b>Stored Image ID:</b> {submittedReceipt.beforeImageId}
                  </span>
                )}
                {submittedReceipt.aiEvaluated ? (
                  <span>
                    <b>AI Pothole Assessment:</b> Severity{' '}
                    {submittedReceipt.aiSeverityLevel} (Score:{' '}
                    {submittedReceipt.aiScore}/100, Potholes:{' '}
                    {submittedReceipt.aiPotholeCount})
                  </span>
                ) : (
                  submittedReceipt.aiMessage && (
                    <span>
                      <b>AI Assessment Notice:</b> {submittedReceipt.aiMessage}
                    </span>
                  )
                )}
              </div>

              <div className="receipt-actions">
                <button
                  type="button"
                  className="btn-submit-grievance"
                  onClick={() => onTrackNewGrievance(submittedReceipt.id)}
                >
                  TRACK THIS GRIEVANCE
                </button>
                <button
                  type="button"
                  className="btn-secondary-outline"
                  onClick={() => setSubmittedReceipt(null)}
                >
                  REGISTER ANOTHER GRIEVANCE
                </button>
              </div>
            </div>
          ) : (
            <form className="grievance-form" onSubmit={handleSubmit}>
              {submitError && (
                <div className="photo-error-text" role="alert">
                  {submitError}
                </div>
              )}

              <div className="form-row-two">
                <div className="grievance-group">
                  <label>Citizen Name</label>
                  <input type="text" value={currentUser.name} readOnly />
                </div>

                <div className="grievance-group">
                  <label>Contact Number</label>
                  <input type="text" value={currentUser.contact} readOnly />
                </div>
              </div>

              <div className="form-row-two">
                <div className="grievance-group">
                  <label>Municipal Department *</label>
                  <select
                    value={selectedDeptId}
                    onChange={(e) => handleDepartmentChange(e.target.value)}
                  >
                    {departments.length === 0 ? (
                      <option value="">
                        Roads &amp; Pothole Maintenance Division
                      </option>
                    ) : (
                      departments.map((dept) => (
                        <option key={dept.id} value={dept.id}>
                          {dept.name}
                        </option>
                      ))
                    )}
                  </select>
                </div>

                <div className="grievance-group">
                  <label>Grievance Category *</label>
                  {isPotholeDept ? (
                    <select
                      value={issueType}
                      onChange={(e) => setIssueType(e.target.value)}
                    >
                      {POTHOLE_CATEGORIES.map((cat) => (
                        <option key={cat} value={cat}>
                          {cat}
                        </option>
                      ))}
                    </select>
                  ) : (
                    <input
                      type="text"
                      value={issueType}
                      onChange={(e) => setIssueType(e.target.value)}
                      required
                    />
                  )}
                </div>
              </div>

              {!isPotholeDept && selectedDept && (
                <p className="map-hint">
                  Note: AI pothole severity detection runs only for the Roads &amp;
                  Pothole Maintenance Division. Submissions for{' '}
                  <b>{selectedDept.name}</b> are saved and routed directly.
                </p>
              )}

              <div className="grievance-group">
                <label>Detailed Description *</label>
                <textarea
                  rows="3"
                  placeholder="Describe the issue size, severity, road lane, or landmark details..."
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  required
                />
              </div>

              <div className="grievance-group">
                <label>Address / Road Location *</label>
                <input
                  type="text"
                  placeholder="Enter road name, landmark, or area (or pick on map below)"
                  value={location}
                  onChange={(e) => setLocation(e.target.value)}
                  required
                />

                <div className="location-toolbar">
                  <button
                    type="button"
                    className="btn-gps"
                    onClick={handleUseCurrentLocation}
                    disabled={locatingGps}
                  >
                    📍{' '}
                    {locatingGps
                      ? 'Fetching Device Location...'
                      : 'Use Current Location'}
                  </button>
                  <span className="coords-pill">
                    Lat: {coords.lat}, Lng: {coords.lng} &bull; Zoom:{' '}
                    {zoomScale.toFixed(1)}x
                  </span>
                </div>

                <div
                  className="map-pin-wrapper"
                  title="Click anywhere on the map to pin location"
                >
                  <iframe title="Grievance Location Map" src={mapUrl} />
                  <div
                    className="map-click-overlay"
                    onClick={handleMapClick}
                  />
                  <div className="map-zoom-controls">
                    <button
                      type="button"
                      className="map-zoom-btn"
                      onClick={handleZoomIn}
                      aria-label="Zoom in map"
                      title="Zoom in"
                    >
                      +
                    </button>
                    <button
                      type="button"
                      className="map-zoom-btn"
                      onClick={handleZoomOut}
                      aria-label="Zoom out map"
                      title="Zoom out"
                    >
                      −
                    </button>
                  </div>
                  <span
                    className="map-pin-marker"
                    style={{
                      left: `${pinPosition.x}%`,
                      top: `${pinPosition.y}%`,
                    }}
                  >
                    📍
                  </span>
                </div>
                <span className="map-hint">
                  Tip: Click anywhere on the map to drop a pin, use + / − in
                  the top-right to zoom without pinning, or click &ldquo;Use
                  Current Location&rdquo;.
                </span>
              </div>

              <div className="grievance-group">
                <label>
                  Upload Site Photograph (JPG, JPEG, PNG, or GIF)
                </label>
                <div className="photo-upload-box">
                  <input
                    type="file"
                    accept=".jpg,.jpeg,.png,.gif,image/jpeg,image/png,image/gif"
                    onChange={handlePhotoChange}
                  />
                  {photoError && (
                    <p className="photo-error-text">{photoError}</p>
                  )}
                  {photoPreview && (
                    <div className="photo-preview-wrapper">
                      <img src={photoPreview} alt="Uploaded site preview" />
                    </div>
                  )}
                </div>
              </div>

              <div className="form-actions-bar">
                <button
                  type="submit"
                  className="btn-submit-grievance"
                  disabled={submitting}
                >
                  {submitting
                    ? 'SUBMITTING GRIEVANCE...'
                    : 'REGISTER GRIEVANCE'}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </main>
  );
}

export default LodgeGrievance;
