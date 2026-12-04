package com.example.myapplication;

import static android.app.ProgressDialog.show;
import static android.content.ContentValues.TAG;

import android.Manifest;
import android.app.ActionBar;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.telephony.SmsManager;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigationrail.NavigationRailView;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.OutputStream;

public class MainActivity extends AppCompatActivity implements LocationListener {

    private static final int MY_PERMISSION_ACCESS_FINE_LOCATION = 1;
    private static final int MY_PERMISSION_ACCESS_COARSE_LOCATION = 2;
    SwipeRefreshLayout swipeRefreshLayout;
    private TextView text_network;
    private TextView text_gps;
    private final String[] permissions = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.INTERNET
    };
    private TextView longitude;
    private TextView latitude;
    private double longitudeD;
    private double latitudeD;
    private TextView bestpovider;
    private TextView archivaldata;
    private MapView osm;
    private MapController mapController;
    Criteria criteria;
    LocationManager locationManager;
    String bp;
    Location location;
    private Marker marker;
    private static final String SMS_NUMBER = "730780774";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        swipeRefreshLayout = findViewById(R.id.main);
        text_network = findViewById(R.id.text_network);
        text_gps = findViewById(R.id.text_gps);
        swipeRefreshLayout.setOnRefreshListener(() -> {
            swipeRefreshLayout.setRefreshing(false);
//            boolean connection = isNetworkAvailable();
//            if (connection) {
//                text_network.setText("internet connect");
//                text_network.setTextColor(Color.GREEN);
//            } else {
//                text_network.setText("no internet");
//                text_network.setTextColor(Color.RED);
//            }
            boolean connection = isNetworkAvailable();
            if (connection) {
                text_network.setText("internet connected");
                text_network.setTextColor(Color.GREEN);
            } else {
                text_network.setText("no internet");
                text_network.setTextColor(Color.RED);
            }
        });
        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        boolean gpsEnabled = locationManager != null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);

        if (gpsEnabled) {
            text_gps.setText("GPS enabled");
            text_gps.setTextColor(Color.GREEN);
        } else {
            text_gps.setText("GPS disabled");
            text_gps.setTextColor(Color.RED);
        }
        swipeRefreshLayout.setColorSchemeColors(Color.YELLOW);
        bestpovider = findViewById(R.id.bestprovider);
        longitude = findViewById(R.id.longitude);
        latitude = findViewById(R.id.latitude);
        archivaldata = findViewById(R.id.archival_data);

        criteria = new Criteria();
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        bp = locationManager.getBestProvider(criteria, true);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, permissions, 1);
            return;
        }
        String bp = locationManager.getBestProvider(criteria, true);
        Log.i("AN", "onCreate: " + bp);

        bestpovider.setText(String.format("Best provider: %s", bp));

        if (bp != null) {
            location = locationManager.getLastKnownLocation(bp);
            locationManager.requestLocationUpdates(
                    bp,
                    1000,
                    1,
                    this
            );
        }
        osm = findViewById(R.id.osm);
        Context context = getApplicationContext();
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context));
        osm.setTileSource(TileSourceFactory.MAPNIK);
        osm.setBuiltInZoomControls(true);
        osm.setMultiTouchControls(true);
        mapController = (MapController) osm.getController();
        mapController.setZoom(12);
        XYTileSource cyclOSM = new XYTileSource(
                "CyclOSM",
                0, 20, 256, ".png",
                new String[]{
                        "https://a.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        "https://b.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        "https://c.tile-cyclosm.openstreetmap.fr/cyclosm/"
                },
                "© OpenStreetMap contributors, CyclOSM"
        );
        osm.setTileSource(cyclOSM);
        if (location != null) {
            latitudeD = location.getLatitude();
            longitudeD = location.getLongitude();
        }
        GeoPoint geoPoint = new GeoPoint(latitudeD, longitudeD);
        mapController.setCenter(geoPoint);
        mapController.animateTo(geoPoint);
        //addMarkerToMap(geoPoint);
        osm.setMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                Log.i("GPSA", "onScroll()");
                return false;
            }
            @Override
            public boolean onZoom(ZoomEvent event) {
                Log.i("GPSA", "onZoom()");
                return false;
            }
        });
//        Drawable drawable = getResources().getDrawable(R.drawable.marker, null);
//        Bitmap bitmap = Bitmap.createScaledBitmap(
//                ((BitmapDrawable) drawable).getBitmap(),
//                35,
//                35,
//                true
//        );
//        drawable = new BitmapDrawable(getResources(), bitmap);
//        marker.setIcon(drawable);
        marker = new Marker(osm);
        marker.setPosition(geoPoint);
        marker.setTitle("My location");
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        Drawable drawable = getResources().getDrawable(R.drawable.marker, getTheme());
        if (drawable instanceof BitmapDrawable) {
            Bitmap originalBitmap = ((BitmapDrawable) drawable).getBitmap();
            Bitmap bitmap = Bitmap.createScaledBitmap(
                    originalBitmap,
                    35,
                    35,
                    true
            );
            BitmapDrawable resizedDrawable = new BitmapDrawable(getResources(), bitmap);
            marker.setIcon(resizedDrawable);
        } else {
            marker.setIcon(drawable);
        }
        osm.getOverlays().add(marker);
        osm.invalidate();
        NavigationRailView navigationRailView = findViewById(R.id.navigation_rail);
        navigationRailView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.alarms) {          // SMS
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
                    sendSms();
                } else {
                    smsPermissionLauncher.launch(Manifest.permission.SEND_SMS);
                }
            } else if (itemId == R.id.schedule) {
                saveMapImage();
            } else if (itemId == R.id.timer) {
                shareResults();
            }
            return false;
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case MY_PERMISSION_ACCESS_FINE_LOCATION: {
                if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_FINE_LOCATION)
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d("GPSA", " uprawnień" + requestCode + permissions[0] + grantResults[0]);
                    Log.d(TAG, "Permissions ACCESS_FINE_LOCATION was granted");
                    Toast.makeText(this, "Permissions ACCESS_FINE_LOCATION was granted", Toast.LENGTH_SHORT).show();
                    this.recreate();
                } else {
                    Log.d(TAG, "Permission ACCESS_FINE_LOCATION denied");
                    Toast.makeText(this, "Permission ACCESS_FINE_LOCATION denied", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            case MY_PERMISSION_ACCESS_COARSE_LOCATION: {
                if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_COARSE_LOCATION)
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d("GPSA", "uprawnienia" + requestCode + permissions[0] + grantResults[0]);
                    Log.d(TAG, "Permissions ACCESS_COARSE_LOCATION was granted");
                    Toast.makeText(this, "Permissions ACCESS_COARSE_LOCATION was granted", Toast.LENGTH_SHORT).show();
                    this.recreate();
                } else {
                    Log.d(TAG, "Permission ACCESS_COARSE_LOCATION denied");
                    Toast.makeText(this, "Permission ACCESS_COARSE_LOCATION denied", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            default:
                Log.d(TAG, "Another permissions");
        }
    }

    private void updateMap(Location location) {
        latitudeD = location.getLatitude();
        longitudeD = location.getLongitude();

        latitude.setText(String.format("Latitude: %s", latitudeD));
        longitude.setText(String.format("Longitude: %s", longitudeD));
        archivaldata.setText(String.format("%s %s   :   %s\n", archivaldata.getText(), latitudeD, longitudeD));
        GeoPoint geoPoint = new GeoPoint(latitudeD, longitudeD);
        marker.setPosition(geoPoint);
        osm.invalidate();
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        updateMap(location);
        Toast.makeText(this, "Location updated", Toast.LENGTH_SHORT).show();
    }

    private boolean isNetworkAvailable() {
        android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        android.net.Network network = cm.getActiveNetwork();
        if (network == null) return false;
        android.net.NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
        if (capabilities == null) return false;
        return capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) && capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private String coordsText() {
        return longitudeD + " " + latitudeD;
    }

    private void sendSms() {
        try {
            SmsManager smsManager;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                smsManager = getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }
            smsManager.sendTextMessage(SMS_NUMBER, null, coordsText(), null, null);
            Toast.makeText(this, "SMS wysłany", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e("GPSA", "SMS error", e);
            Toast.makeText(this, "Nie udało się wysłać SMS", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveMapImage() {
        if (osm == null || osm.getWidth() == 0 || osm.getHeight() == 0) {
            Toast.makeText(this, "Mapa nie jest gotowa", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap bitmap = Bitmap.createBitmap(osm.getWidth(), osm.getHeight(), Bitmap.Config.ARGB_8888);
        osm.draw(new Canvas(bitmap));

        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "mapa_" + System.currentTimeMillis() + ".png");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures");

        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            Toast.makeText(this, "Nie udało się zapisać mapy", Toast.LENGTH_SHORT).show();
            return;
        }
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            Toast.makeText(this, "Mapa zapisana w Pictures", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e("GPSA", "Save map error", e);
            Toast.makeText(this, "Błąd zapisu mapy", Toast.LENGTH_SHORT).show();
        }
    }

    private void shareResults() {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, coordsText());
        startActivity(Intent.createChooser(intent, "Udostępnij współrzędne"));
    }
    private final ActivityResultLauncher<String> smsPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
        if (granted) {
            sendSms();
        } else {
            Toast.makeText(this, "Brak uprawnienia SEND_SMS", Toast.LENGTH_SHORT).show();
        }
    });
}