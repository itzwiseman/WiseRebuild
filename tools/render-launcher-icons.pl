#!/usr/bin/env perl
# Renders the legacy launcher PNGs (API 24–25) from the same geometry used by
# drawable/ic_launcher_foreground.xml. No external imaging tools: raw RGBA into a
# hand-rolled PNG container.
#
# Usage: perl tools/render-launcher-icons.pl
# Writes app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher[_round].png

use strict;
use warnings;
use Compress::Zlib qw(crc32 compress);
use File::Path qw(make_path);
use File::Basename qw(dirname);

my $ROOT = dirname(dirname(__FILE__));
my $BLUE = [0x34, 0x82, 0xFF];
my $WHITE = [0xFF, 0xFF, 0xFF];

# The mark: a W whose outer strokes run the full height of the safe zone and whose
# inner peak stops short, so it reads as a monogram at 48 dp and as a stack of
# chevrons up close. Coordinates are fractions of the 108 dp canvas.
my @STROKE = (
    [ 28/108, 36/108 ],
    [ 40/108, 73/108 ],
    [ 54/108, 52/108 ],
    [ 68/108, 73/108 ],
    [ 80/108, 36/108 ],
);
my $STROKE_HALF = (8.5 / 108) / 2;
my $CORNER_RADIUS = 0.22 * 1.0;

sub seg_distance {
    my ( $px, $py, $ax, $ay, $bx, $by ) = @_;
    my $vx = $bx - $ax;
    my $vy = $by - $ay;
    my $wx = $px - $ax;
    my $wy = $py - $ay;
    my $len2 = $vx * $vx + $vy * $vy;
    my $t = $len2 > 0 ? ( $wx * $vx + $wy * $vy ) / $len2 : 0;
    $t = 0 if $t < 0;
    $t = 1 if $t > 1;
    my $dx = $px - ( $ax + $t * $vx );
    my $dy = $py - ( $ay + $t * $vy );
    return sqrt( $dx * $dx + $dy * $dy );
}

sub in_tile {
    my ( $x, $y, $round ) = @_;
    if ($round) {
        my $dx = $x - 0.5;
        my $dy = $y - 0.5;
        return $dx * $dx + $dy * $dy <= 0.25;
    }
    my $r = $CORNER_RADIUS;
    my $dx = abs( $x - 0.5 ) - ( 0.5 - $r );
    my $dy = abs( $y - 0.5 ) - ( 0.5 - $r );
    $dx = 0 if $dx < 0;
    $dy = 0 if $dy < 0;
    return $dx * $dx + $dy * $dy <= $r * $r;
}

sub in_mark {
    my ( $x, $y ) = @_;
    for my $i ( 0 .. $#STROKE - 1 ) {
        my ( $ax, $ay ) = @{ $STROKE[$i] };
        my ( $bx, $by ) = @{ $STROKE[ $i + 1 ] };
        return 1 if seg_distance( $x, $y, $ax, $ay, $bx, $by ) <= $STROKE_HALF;
    }
    return 0;
}

sub render {
    my ( $size, $round ) = @_;
    my $ss   = 4;
    my $step = 1.0 / $ss;
    my @rows;

    for my $py ( 0 .. $size - 1 ) {
        my $row = "\x00";
        for my $px ( 0 .. $size - 1 ) {
            my ( $tile_hits, $mark_hits ) = ( 0, 0 );
            for my $sy ( 0 .. $ss - 1 ) {
                for my $sx ( 0 .. $ss - 1 ) {
                    my $x = ( $px + ( $sx + 0.5 ) * $step ) / $size;
                    my $y = ( $py + ( $sy + 0.5 ) * $step ) / $size;
                    next unless in_tile( $x, $y, $round );
                    $tile_hits++;
                    $mark_hits++ if in_mark( $x, $y );
                }
            }
            my $samples = $ss * $ss;
            my $alpha   = int( 255 * $tile_hits / $samples + 0.5 );
            my ( $r, $g, $b );
            if ( $tile_hits == 0 ) {
                ( $r, $g, $b ) = ( 0, 0, 0 );
            }
            elsif ( $mark_hits == 0 ) {
                ( $r, $g, $b ) = @$BLUE;
            }
            else {
                my $t = $mark_hits / $tile_hits;
                $r = int( $BLUE->[0] + ( $WHITE->[0] - $BLUE->[0] ) * $t + 0.5 );
                $g = int( $BLUE->[1] + ( $WHITE->[1] - $BLUE->[1] ) * $t + 0.5 );
                $b = int( $BLUE->[2] + ( $WHITE->[2] - $BLUE->[2] ) * $t + 0.5 );
            }
            $row .= pack( 'C4', $r, $g, $b, $alpha );
        }
        push @rows, $row;
    }
    return \@rows;
}

sub write_png {
    my ( $path, $w, $h, $rows ) = @_;
    my $raw = join( '', @$rows );
    my $idat = compress($raw);
    die "compress failed for $path" unless defined $idat;

    my $ihdr = pack( 'N2C5', $w, $h, 8, 6, 0, 0, 0 );
    my $chunk = sub {
        my ( $type, $data ) = @_;
        return pack( 'N', length $data ) . $type . $data . pack( 'N', crc32( $type . $data ) );
    };

    open my $fh, '>:raw', $path or die "open $path: $!";
    print {$fh} "\x89PNG\r\n\x1a\n";
    print {$fh} $chunk->( 'IHDR', $ihdr );
    print {$fh} $chunk->( 'IDAT', $idat );
    print {$fh} $chunk->( 'IEND', '' );
    close $fh or die "close $path: $!";
}

my %density = (
    mdpi    => 48,
    hdpi    => 72,
    xhdpi   => 96,
    xxhdpi  => 144,
    xxxhdpi => 192,
);

for my $density ( sort keys %density ) {
    my $size = $density{$density};
    my $dir  = "$ROOT/app/src/main/res/mipmap-$density";
    make_path($dir);
    for my $round ( 0, 1 ) {
        my $name = $round ? 'ic_launcher_round.png' : 'ic_launcher.png';
        my $rows = render( $size, $round );
        write_png( "$dir/$name", $size, $size, $rows );
        print "wrote $dir/$name ($size x $size)\n";
    }
}

# Android TV banner (320 x 180): the same W, centred on the flat blue plate.
sub render_banner {
    my ( $w, $h ) = @_;
    my $scale = $h / 67.0;
    my $ss    = 3;
    my @rows;
    for my $py ( 0 .. $h - 1 ) {
        my $row = "\x00";
        for my $px ( 0 .. $w - 1 ) {
            my $hits = 0;
            for my $sy ( 0 .. $ss - 1 ) {
                for my $sx ( 0 .. $ss - 1 ) {
                    my $cx = 54 + ( $px + ( $sx + 0.5 ) / $ss - $w / 2 ) / $scale;
                    my $cy = 54 + ( $py + ( $sy + 0.5 ) / $ss - $h / 2 ) / $scale;
                    $hits++ if in_mark( $cx / 108, $cy / 108 );
                }
            }
            my $t = $hits / ( $ss * $ss );
            my ( $r, $g, $b ) = map { int( $BLUE->[$_] + ( $WHITE->[$_] - $BLUE->[$_] ) * $t + 0.5 ) } 0 .. 2;
            $row .= pack( 'C4', $r, $g, $b, 255 );
        }
        push @rows, $row;
    }
    return \@rows;
}

my $banner = "$ROOT/app/src/main/res/drawable-xhdpi/tv_banner.png";
write_png( $banner, 320, 180, render_banner( 320, 180 ) );
print "wrote $banner (320 x 180)\n";
